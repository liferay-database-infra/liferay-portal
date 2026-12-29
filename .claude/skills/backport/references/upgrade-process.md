# Backporting an Upgrade Process

Applies when the cherry-pick touches `PortalUpgradeProcessRegistryImpl`. For the upgrade step registrator of a module, read `references/module-schema.md` and not this file. The registry conflict is expected, because the target lacks everything master added after the branch point. Choosing the schema version is the whole job here, and getting it wrong silently loses upgrades on a customer's database. Never just copy master's number, and never renumber entries the target already has.

## The Mechanism That Decides Everything

`PortalUpgradeProcess.getPendingSchemaVersions` runs `_upgradeVersionTreeMap.tailMap(fromSchemaVersion, false)`, strictly greater than the database's current version. **Any version at or below where a database already sits never runs, permanently.**

Two upgrade paths must both stay correct:

1. **On the target branch.** A database upgrading within the release branch runs everything above its current version. Easy, and the only one people check.
1. **The forward path.** That same customer later moves to another branch, which may be the next quarterly, a later one, or master. Whatever version the release branch left them at now censors the target's whole registry through the same `tailMap`. This is where the damage happens, and it is invisible from the backport PR. It is not one path but many, so see Check Every Upgrade Path below.

## Why Master Always Has Entries The Release Branch Will Never Get

Only bug fixes are backported. Stories stay on master and upward. **No BPR ticket means it is not a bug fix, so it is never coming to the release branch**, and its upgrade will only ever run on the forward path.

Confirm the type per neighbouring version rather than assuming, since this drives everything:

```bash
curl -s -u "${JIRA_API_USER}:${JIRA_API_TOKEN}" -H "Accept: application/json" \
  "https://liferay.atlassian.net/rest/api/3/issue/<KEY>?fields=issuetype,status,summary"
```

Worked example on release-2026.q3, where master holds 38.7.7 LPD-98544 (Story), 38.8.0 LPD-101498 (Bug), 38.8.1 LPD-99950 (Bug), 38.8.2 LPD-82361 (Story). The two Stories will never exist on q3, so **the version q3 leaves a database at must sort below 38.7.7**, or the audit configuration upgrade is lost forever for every q3 customer.

If master already uses the next micro of the target, read `references/upgrade-gap.md`. It tells how to free the number on master. Do not use a qualifier such as `38.7.7.step-1`: the database team rejects it.

## Check Every Upgrade Path, Not Just The One To Master

A customer does not only go from a release branch to master. They can move q1.1 to q1.2 within a branch, q1 to q2, or jump straight from q1 to the latest quarterly. **Every pair has to be coherent**, so a version is never chosen against master alone.

Two properties keep the whole set safe, and both must hold:

1. **The same backported fix takes the same number on every branch that shares a base.** q1 and q2 both sit at 38.2.10, so this fix takes 38.2.11 on both. That is what makes q1 to q2 safe: the customer already ran 38.2.11, and q2's 38.2.11 is the same upgrade, so skipping it is correct. The failure this prevents is two *different* fixes claiming one number on two branches, where moving across silently loses one.
1. **A lower branch's numbers stay below the next branch's.** q1 and q2 end at 38.2.11 while q3's entries start again from 38.3.0 upward, so jumping q2 to q3 replays everything q3 has that q2 never did. Some upgrades re-run, which is fine and expected; nothing is skipped.

Verify the whole matrix rather than reasoning about it. `schema.py` reads each ref's registry and prints the skip set for every ordered pair, which is the entries the target holds at or below the source's maximum version whose registered process differs from the source's at that same version. Those are the ones the customer never ran and never will:

```bash
python3 <skill-dir>/schema.py \
	--ref <ee-remote>/release-2026.q1 --ref <ee-remote>/release-2026.q2 \
	--ref <ee-remote>/release-2026.q3 --ref <ee-remote>/master \
	--candidate 38.2.11
```

Give the refs lowest branch first and master last, since that order is what defines the forward paths. With `--candidate` it also prints where that number lands on every ref, what a database left at it would skip on each path, and the neighbouring entries with the commits that put them there. It compares with `Version` semantics, including the blank-qualifier negation, never with string or tuple ordering, and it decides nothing: the number is still chosen in the report below.

The release branches live on `liferay-portal-ee`, so run it from an EE checkout or fetch those refs first. The public mirror has master only, and the script says so rather than comparing one ref against itself.

Confirmed for this fix across all six paths: q1 to q2, q1 to q3, q2 to q3 and each branch to master skip nothing, the only entry dropped being master's `DummyUpgradeProcess` at 34.1.0, which superseded the real `UpgradeDB2` that the branches still run there. Skipping a no-op you have already satisfied is not a loss.

## Constraints On The Number

- **No major or minor bumps in a backport.** The version must stay under master's next entry, which a bump cannot do by definition.
- Never renumber or repurpose a version the target already has. Never give a number a different meaning than it has on master **while master still has a real process there**: taking master's live 38.7.7 for a different process makes the same number mean two things on two branches, and master's own 38.7.7 is then skipped by collision. Opening a gap is the sanctioned exception and the only one, because it turns master's entry into a `DummyUpgradeProcess` first, so the collision skips nothing.
- The property is **branch-wide, not per-PR**: it holds only if *every* portal-schema backport on that branch stays below master's next never-backported entry. A single backport registering at or above it destroys the guarantee for every customer on that branch, so it has to be agreed with the release team and with whoever owns the sibling BPRs.

## Check The Siblings Before Choosing

Adjacent versions usually belong to other tickets backported in the same batch, sometimes by another team, and the block should land together in master's relative order:

```bash
jql='project = BPR AND summary ~ "<target>" ORDER BY created DESC'
curl -s -u "${JIRA_API_USER}:${JIRA_API_TOKEN}" -H "Accept: application/json" -G \
  --data-urlencode "jql=$jql" --data-urlencode "fields=summary,status,assignee" \
  "https://liferay.atlassian.net/rest/api/3/search/jql"
```

`schema.py --candidate` already prints each neighbouring version with the commits that changed how often that number appears, which is usually the process's own ticket and, for a number that has been moved, the key of whoever moved it. Take the keys from there and report per neighbour: issue type, is it already on the target, does a BPR exist, who owns it, is a PR open. `--shipped '<version>*'` adds whether the target has shipped at all; no tags means nothing is upgraded in the field yet and ordering mistakes are still recoverable.

## The Upgrade Must Be Safe To Re-Run

Under every correct option the upgrade runs a second time on the forward path, from master's own registration. Confirm it is a no-op when already applied and say so in the report. `LayoutDuplicateExternalReferenceCodeUpgradeProcess` qualifies because its query only selects groups `having count(*) > 1`, so once the duplicates are gone it matches nothing. **An upgrade that is not re-runnable cannot take a slot below master's entry**, which removes the only clean option and forces an escalation.

## Report Before Pushing

For an upgrade-process backport, always get a decision before pushing. Show: the version chosen and why, each neighbouring version with its ticket, issue type and backport status, the explicit list of what a customer would skip on the forward path per candidate version, whether the process is re-runnable, and whether the choice depends on other teams' backports doing the same.

When the choice needs a gap, the report also carries the master side: the exact master diff, which entry moves and whose ticket owns it, whether that team has confirmed a second run is safe, and the statement that the master pull merges first. Two pulls on two branches with an ordering between them is the deliverable, not one.
