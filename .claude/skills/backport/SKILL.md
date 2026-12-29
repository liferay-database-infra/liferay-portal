---
name: backport
description: Backport a fix to a Liferay patch version or a release branch. Use when the user asks to backport a ticket, works a BPR ticket, asks which schema version a backported upgrade process registers, or ships a fix that is only on a release branch.
argument-hint: "<ticket-key> <target> [beginner|advanced]"
---

# Backport a Fix to a Patch Version or Release Branch

Create a backport branch for a Liferay ticket by branching off a target ref and cherry-picking the fix commits from master, then push it. How the branch is delivered depends on the target (see Finalize): a **release branch** (BPR) gets a pull request to the Liferay repo, while a **patch version** is submitted by hand through Patcher Portal.

This skill exists for the manual fallback, and you only reach for it when the automated path fails. For a release branch, a **BPR** (Backport Request) ticket is opened when the automated backport *fails to auto cherry-pick* onto a specific release version. For a patch version, you run this skill when Patcher Portal's *auto fix* option cannot produce the fix automatically. Conflicts during the cherry-pick are therefore the expected case here, not an anomaly.

## Prerequisites

Abort when the working tree has uncommitted changes - the cherry-pick needs a clean tree.

In the commands below, `<skill-dir>` is the directory of this file: `.claude/skills/backport` in the repo, or `~/.claude/skills/backport` for a personal copy.

## Steps and Progress

Each run does these steps in this order. The user must see where the run is.

1. Resolve the ticket and the target
2. Find the fix commits
3. Make the test branch (patch version) or the backport branch (release branch)
4. Build the worktree
5. Run the tests of the fix
6. Make the Patcher branch
7. Compile against the release
8. Probe the customer build
9. Push the branches
10. Open the pull or give the Patcher forms
11. Report the summary

At the start and at the end of each step, print one line, on its own line: `Step 5/11 Run the tests of the fix: running 3 tests`, then `Step 5/11 Run the tests of the fix: done, 3 passed`. If a step is skipped or blocked, say why: `Step 6/11 Make the Patcher branch: skipped, release branch target`.

## Read Only What the Run Needs

Each row is one file in `references/`. Read a file only when its condition is true, at the step in the first column. Do not read the others.

| Step | If | Read |
| --- | --- | --- |
| 1 | the ticket is an LPP | `lpp-ticket.md` |
| 1 | the LPP names an LPE key | `lpe-security-fix.md` |
| 1 | there is a BPR ticket | `bpr-tickets.md` |
| 1 | nobody named the target branches | `target-branches.md` |
| 2 | master has no fix commit | `no-master-commit.md` |
| 2 | always, before the first pick | `locate-rules.md` |
| 3 | always, before the first pick | `build-and-test.md` |
| 3 | a pick has a conflict | `conflicts.md` |
| 3 | the fix changes `PortalUpgradeProcessRegistryImpl` | `upgrade-process.md`, and `schema-py.md` for the script |
| 3 | the fix changes the upgrade step registrator of a module | `module-schema.md` |
| 6 | patch version | `patch-version-constraints.md` |
| 6 | the build of the customer already has this fix | `replace-a-fix.md` |
| 7 | the bundle of the target is not in `<bundles-dir>` | `release-bundle.md` |
| 7 | the compile prints errors | `compile-output.md` |
| 8 | patch version | `probe-customer-build.md` |
| 9 | release branch | `lbm-rules.md` |
| 10 | patch version | `patcher-portal-forms.md` |
| 10 | the build shows Rebase Conflict | `rebase-conflicts.md` |
| 10 | the build or a fix shows Failed | `failed-build.md` |

If a number of an upgrade is wrong, customers lose upgrades with no message. Never copy the number of master.

## Resolve the Inputs

Resolve two values from `${ARGUMENTS}`. Ask the user for whichever is missing.

- **Ticket** - an LPD fix ticket, such as `LPD-94368`, or an LPP customer ticket, such as `LPP-65959` (or a browse URL).
- **Target** - the ref to backport onto. Two forms, distinguished by shape:
  - A **patch version**, such as `2026.q1.7` - a Git **tag** on `<ee-remote>`.
  - A **release branch**, such as `release-2026.q1` - a **branch** on `<ee-remote>`.

  `<ee-remote>` is the `liferay/liferay-portal-ee` remote.

  The idea is the same either way: branch off the target, then cherry-pick.
- **Level** - `beginner` or `advanced`, for the Patcher Portal output. The default is `advanced`.
- **Patcher build** - for a patch version only. This is the Patcher branch of the latest build of the customer: the tag `fix-pack-fix-<fixId>`, which is the target tag with each fix of the build merged in. The ID is the one of the Type **Generated** fix of the build, not the ID of the build. Ask the user for it before the first pick. Accept the compare URL (`https://github.com/liferay/liferay-portal-ee/compare/7.4.13-u60...fix-pack-fix-301673081`), the tag, or the fix ID. If the account has no build, there is nothing to probe. Say so, and skip Probe the Customer Build.

**When given an LPD**, the LPP of the build is the LPP in its `fixes` links whose Affects versions is the target. If none or more than one matches, ask the user. Then list the branches that exist already with `git ls-remote <remote> 'refs/heads/*<target>'`, and keep each one whose name has the key.

## Locate the Fix Commits

Find every commit for the ticket, searching in this order and stopping at the first remote that has them:

1. **`<ee-remote>/master`** - `git fetch <ee-remote> master`, then `git log <ee-remote>/master --oneline --grep="<TICKET>"`.

1. **`brian/master`** - the fix often lands here before it syncs to `<ee-remote>/master`. `git fetch brian master`, then `git log brian/master --oneline --grep="<TICKET>"`.

There are usually several commits (e.g. the fix plus a separate "Unit tests" commit, plus any "SF" source-formatter commits). List them all to the user and confirm before proceeding. Note the **chronological order** (oldest first) - cherry-picks must be applied in that order.

## Create the Backport Branch

Fetch the target, and branch off it. The new branch is named `<TICKET>-<target>`.

**A patch version gets two branches: a local test branch with the tests, then the Patcher branch with only the fix.** Make the test branch first.

**`<TICKET>` is the LPD key of each fix that the branch holds, never the LPP.** One patch can serve more than one customer, so the customer ticket does not go in the name. If the branch holds more than one LPD, write all the keys in commit order, with a hyphen between them, for both targets: `LPD-105885-LPD-103742-2026.q1.12` and `LPD-105885-LPD-103742-release-2026.q1`. The Patcher forms take the keys with commas, and the skill gives them in that form. Patcher cuts a name longer than 75 characters. The CI bot closes a release-branch pull when the sender branch name has a comma. It accepts letters, numbers, hyphens, underscores, and dots. This closed https://github.com/liferay/liferay-portal-ee/pull/41421 and https://github.com/liferay/liferay-portal-ee/pull/41422 on 2026-10-28.

If a fix can ship alone (for example a regression fix that another team owns), put it on its own branch off the same target: `LPD-106119-2026.q1.12`.

```bash
git fetch <ee-remote> <ref>
git checkout -b <TICKET>-<target> FETCH_HEAD
```

`<ref>` is `refs/tags/<target>` for a patch version, and `<target>` for a release branch. `LPD-94368` to `2026.q1.7` gives the branch `LPD-94368-2026.q1.7`.

When the branch already exists, check the remote with the loop of Push the Branch. If each branch is pushed at the local head, tell the user that the branches are pushed already. Then go to Finalize and say what is left to do. If a branch is not pushed, or is not at the local head, ask the user whether to reuse or recreate it.

## Cherry-Pick the Commits

Cherry-pick the commits from Locate the Fix Commits in chronological order (oldest first):

```bash
git cherry-pick <oldest-sha> <next-sha> ...
```

**When the target is a patch version, the Patcher branch takes no test commits**, and no `packageinfo` or `bnd.bnd` commit. The tests go on the test branch only.

If a pick has a conflict, resolve it, record it, and continue. Do not stop at each conflict. The rules and the report are in `conflicts.md`.

## Verify

Confirm the branch is clean (`git status`) and the expected commits are present (`git log --oneline -n <count>`).

**Compile the branch against the release before you push it.** A cherry-pick with no conflict can still call a method that the target does not have. Compile the changed files against the jars of the real release bundle.

Pass the remote ref as the base, because a local `release-*` ref can be old.

```bash
<skill-dir>/compile-against-bundle.sh <repo> <ee-remote>/<target> <branch> <bundles-dir>/<bundle>/liferay-dxp
```

The script prints `COMPILES` or the javac errors. In the summary, say that this check does not prove the OSGi build or the runtime behavior.

**Then always build and test the backport.** The compile is only a first check. Do not offer a compile only.

## Push the Branch

Before the push of a patch version, do the probe of `probe-customer-build.md`. A fix that does not merge stops the build with Rebase Conflict.

Push the backport branch to the fork of the user who created it. That remote is normally `origin`, and Patcher Portal reads the branch from it:

```bash
git push -u <remote> <TICKET>-<target>
```

**The remote must be a fork of `liferay-portal-ee`**, for example `git@github.com:<github-username>/liferay-portal-ee.git`. Before the push, read it with `git remote get-url <remote>`. If it is not a fork of `liferay-portal-ee` (for example a `liferay-portal` fork, which has no release tags), stop and ask for the right remote.

**Do not end a backport with a local branch.** Push each branch that the backport made, also a separate branch for a fix that ships alone. Then make sure that the remote has each one at the local head:

```bash
for b in <branch>...; do
	[ "$(git ls-remote <remote> "refs/heads/$b" | cut -f1)" = "$(git rev-parse "$b")" ] && echo "pushed $b" || echo "NOT PUSHED $b"
done
```

If a branch shows `NOT PUSHED`, push it again before the summary.

## Finalize

How the backport is delivered depends on the target:

- **BPR / release branch** - once the branch is ready, open a pull request to the Liferay repo (`liferay/liferay-portal-ee`) with the **release branch as the base** and `<github-username>:<TICKET>-<target>` as the head. Derive `<github-username>` from the URL of the remote that you pushed to (e.g. `git@github.com:jdoe/liferay-portal-ee.git` yields `jdoe`):

	```bash
	gh pr create \
		--base <target> \
		--fill \
		--head <github-username>:<TICKET>-<target> \
		--repo liferay/liferay-portal-ee
	```

- **Patch version (tag)** - do **not** open a pull request. The user submits the pushed branch by hand at https://patcher.liferay.com/group/guest/patching. Give the Create Fix blocks and the build block of `patcher-portal-forms.md`, for the level of the run.

## Summarize

Report:

- The branch name and the target it was created from.
- The commits that were cherry-picked, and any intentionally skipped (and why).
- The pushed remote and branch.
- The delivery path taken: the PR link (BPR), or the Create Fix blocks and the build block (patch version).
- The result of Probe the Customer Build, and each conflict fix branch with the reason for it.
- Each Rebase Conflict fix and what was done for it.
- The step list of Steps and Progress, with the state of each step: done, skipped and why, or blocked and why.
- The test results, and the test branch and its worktree.
