# Patch Version Constraints (Patcher Portal)

These are two different deliverables, not two flavours of the same one. A **release branch (BPR) backport** is a pull request into the product, so it carries the tests and follows the LBM rules in [`SKILL.md`](../SKILL.md). A **patch version** is a patch built for a specific customer through Patcher Portal, carrying only the runtime fix, so it is screened far more narrowly and the failure mode is unhelpful: the fix just fails with no clear reason. Nearly always that is one of the forbidden file types riding along in a cherry-picked commit.

| File | Allowed in a Patcher fix |
| --- | --- |
| `bnd.bnd` | **no** |
| `packageinfo` | **no** |
| Test changes | **no** |
| `build.gradle` | yes |

A patch version only ever exists to fix a **customer bug raised through an LPP**, so the tests are not wanted there in the first place. They stay on master and travel with the release-branch backport. **A patch carries only the solution.** The tests still run before the push, on a local test branch, as `build-and-test.md` says.

So when the target is a **patch version**, the cherry-pick is not simply "all the ticket's commits". Leave out the test commits, and leave out any commit that only bumps a `packageinfo` or edits a `bnd.bnd`. When the fix itself cannot avoid touching one of those, the patch cannot be delivered this way, so say so rather than submitting something that will fail opaquely. Patcher can also show Complete for a fix that changes a `bnd.bnd`. Thus Complete does not prove that the files are right: run the check below.

A patch never changes a version. It replaces modules in a release that is already installed, and other hotfixes and the customer's modules depend on the versions of that release. If the master fix bumps a `packageinfo` or a `bnd.bnd` version because it adds API, the patch still takes the code of the fix and leaves out the bump commit. The fix cannot be delivered as a patch only if the code itself needs a new version, for example a module that imports a package version that the release does not export.

Check the result before submitting:

```bash
git diff <target>..HEAD --name-only | grep -E "bnd\.bnd$|packageinfo$|[Tt]est" || echo "clean for Patcher"
```

This does not apply to a release-branch (BPR) pull, where tests are expected and the bump rules are the LBM ones in [`SKILL.md`](../SKILL.md).

## Keep the Branch Name to 75 Characters

The Branch Name field of Patcher cuts a longer name at 75 characters with no warning. The fix then fails with `Unable to execute Git command ... fetch`, and the log shows the cut name. If the name with all the keys is longer, use only the key of the main fix: `<TICKET>-<target>`. The Content field still takes all the keys. Check the length before the push: `printf %s <branch> | wc --chars`.

## Replace a Fix That Is Already in a Build

In the **Fixes** tab, Type **Patch** is a fix that a person made. Type **Generated** is made by Patcher for a build: it merges all the fixes of the build. Replace only the Patch one. The new build makes its own Generated fix.

1. Read the content of the build from its Generated fix: `git fetch <ee-remote> refs/tags/fix-pack-fix-<fixId>`, then `git log <target>..FETCH_HEAD` and `git diff --stat <target> FETCH_HEAD`. The Tickets List of the new build keeps each key of that fix, also the keys that you did not add.
1. If two fixes change the same files, the new one replaces the old one. Do not put both in the build.
1. After the new fix is Complete, compare its Git Hash with the head of the new branch. If it is the old hash, Patcher used the old fix.
1. After the build, open the module jar of the hotfix, and read `META-INF/MANIFEST.MF`. The versions must be the versions of the release.
