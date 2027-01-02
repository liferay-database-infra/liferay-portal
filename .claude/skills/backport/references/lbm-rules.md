# Backport Review Rules (LBM)

Backport pulls to a `liferay-portal-ee` `release-*` branch are screened automatically by the Liferay Branch Manager against a documented checklist: [Backport PR LBM Rules Review Checklist Explanations](https://liferay.atlassian.net/wiki/spaces/QA/pages/2081391024/Backport+PR+LBM+Rules+Review+Checklist+Explanations). Check the page itself when a rejection cites something not listed here, since the rules change.

If the backport adds a module, also read `lbm-new-module.md`. If it has an upgrade step, also read `lbm-upgrade.md`.

## The API Policy Is Bump-Driven, And Only Major Is An Automatic Reject

bnd's bump already encodes customer impact, so the verdict follows the bump and the diff is only consulted where it matters:

- **major** = breaking: a member or class modified or removed, or a method added to a `@ConsumerType` interface.
- **minor** = additive and backwards compatible: a new class, or a new method on a class or a `@ProviderType` interface.
- **micro** = implementation only, no API change.

Any module `packageinfo` or `bnd.bnd` `Bundle-Version`, including non-model `portal-kernel` packages:

| Change | Bump | Verdict |
| --- | --- | --- |
| Major bump | major | **reject** |
| Exported-API edit whose baseline *requires* a major, even with the bump absent from the diff (never committed, or committed then reverted) and attributable to this pull | major | **reject** |
| Minor on a `portal-kernel` non-model package | minor | review |
| Minor on a non-kernel module | minor | safe, routine |
| Implementation-only | micro | safe |
| A change that never tripped a bump | none | safe |

`kernel.model` is the frozen surface customer code binds to, and gets one extra carve-out, because editing or deleting a member breaks that code even when bnd lets it ride as a minor:

| Change | Bump | Verdict |
| --- | --- | --- |
| Major bump | major | **reject** |
| Minor that edits or deletes existing public API | minor | **reject** |
| Minor that only adds API | minor | review |
| Implementation-only | micro | safe |

"Reject" means do not merge even on a green test signal, and an exception needs explicit sign-off.

**So a backport can never carry a major bump**, and stripping the bump does not rescue it: the baseline requirement alone is grounds for rejection. Minors are a different matter, routine outside `portal-kernel`, a review nudge inside it, and a reject only on `kernel.model` when existing public API is edited or removed.

Reviewers sometimes ask for more than the policy says, for instance to inline a variable purely to avoid a minor. That happened twice on `https://github.com/liferay/liferay-portal-ee/pull/38570`, and the pushback there is what produced the tables above. When a reviewer asks for a code change to dodge a *minor*, cite the policy and ask where the rule is written before diverging the backport from master, since every such edit conflicts with everything backported behind it and erodes the auto cherry-pick over time.

**Check whether a reported bump is even yours.** A reverted commit still sitting on the release branch can make the baseline report a bump in a package your diff never touches. Compare the reported package against your own diff, and when they disagree, rebase onto the latest target branch, force-push, and ask for a retrigger. On that same pull the reported minor was `com.liferay.portal.kernel.model` from someone else's `PortletCategory` revert, while the change only touched `com.liferay.portal.kernel.util`.

## Hard Rejects

- A major semver change or a downgrade.
- A self-revert inside the pull. Leave the commit out, or revert under a new ticket.
- A `Revert "..."` commit, also when it reverts a commit of another ticket that is already on the target branch. Before the push, reword it: the title starts with the key of the pull and tells the result (`<KEY> Restore <thing>`). Remove the line `This reverts commit <sha>.`.
- The original ticket not **Closed** on Jira, unless the backport is a unique fix. The pull stays open two workdays, then is rejected.
- A ticket key that does not exist on Jira, usually a typo with an extra digit.
- A commit message without a valid Jira project prefix (`APIO, ASAH, BLADE, CEREBRO, COMMERCE, CLDSVCS, FARO, IDE, LHC, LOOP, LPD, LPS, LRAC, LRCI, LRDCOM, LRDOCS, LRIS, LRQA, OAUTH2, RELEASE, SYNC, TR, WCM`).
- More than 20 distinct tickets, which nearly always means the base branch is wrong.
- A linked regression not included, when that regression is present on the base branch.
- An unsupported base branch. Supported are the release under preparation, the latest quarterly, and LTS quarterlies in Premium Support. The legacy branches (`ee-6.2.x`, `7.0.x`, `7.1.x`, `7.2.x`, `7.3.x`) warn rather than close.
- A sender branch name with a special character, such as a comma. The bot closes the pull and asks you to rename the branch and send it again.

## Asked To Fix, Not Rejected

- `Language.properties` changed without the region-specific files, which must go in a new commit. Direct per-key translations are no longer allowed in the repo at all, they belong in Crowdin, though `buildLang` is still required.
- `package.json` changed without the matching `yarn.lock` or `package-lock.json`.
- JSON variable naming: `*JSONArray` for a `JSONArray`, `*Element` for an `Element`, `*JSON` for a String of JSON.
- JavaScript `debugger` statements outside tests.
- Front-end theme changes, where the sender is asked whether they are also on the private branch.
- Mixed backports, where fix-packable components and marketplace apps are split into two pulls.
- Third-party library updates, which are not allowed outside master for DXP 7.0 and up.
- A sender branch named after the target branch, which overwrites the upstream branch. Always name the branch `<TICKET>-<target>`, as this skill does.

## Labels And Post-Reviews Triggered Automatically

- Security-related areas notify the Security team and add `pt-app-security-review`.
- Upgrade-related areas notify the Upgrade team and add `pt-upgrade-review`.
- An "Important change" marks the BPR tickets Important and surfaces them in the fix pack release notes.
- Multiple Elasticsearch connectors on the target branch notify the Search SME.

## When Processing Is Skipped Entirely

Sub-repository pulls, pulls from senders that should not send backports (for example `liferay-continuous-integration`), pulls labelled `gauntlet`, and pulls with no valid development-project ticket.
