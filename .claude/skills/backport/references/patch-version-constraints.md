# Patch Version Constraints (Patcher Portal)

These are two different deliverables, not two flavours of the same one. A **release branch (BPR) backport** is a pull request into the product, so it carries the tests and follows the LBM rules in `lbm-rules.md`. A **patch version** is a patch built for a specific customer through Patcher Portal, carrying only the runtime fix, so it is screened far more narrowly and the failure mode is unhelpful: the fix just fails with no clear reason. Nearly always that is one of the forbidden file types riding along in a cherry-picked commit.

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

This does not apply to a release-branch (BPR) pull, where tests are expected and the bump rules are the LBM ones in `lbm-rules.md`.

## Keep the Branch Name to 75 Characters

The Branch Name field of Patcher cuts a longer name at 75 characters with no warning. The fix then fails with `Unable to execute Git command ... fetch`, and the log shows the cut name. If the name with all the keys is longer, use only the key of the main fix: `<TICKET>-<target>`. The Content field still takes all the keys. Check the length before the push: `printf %s <branch> | wc --chars`.
