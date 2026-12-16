# Build and test the backport

A compile against the release jars is only a first check. Build the backport and run its tests before the push.

## Patch version: two branches

A patch version gets two branches off the same target tag:

| Branch | Content | Pushed |
| --- | --- | --- |
| `<KEYS>-<target>-test` | the fix, the tests, and the SF commits | no, it stays local |
| `<TICKET>-<target>` | only the fix, for Patcher | yes |

In the name of the test branch, `<KEYS>` has a hyphen between the keys, never
a comma, because the name also gives the worktree, the bundle, and the
database.

1. Make the test branch off the target tag. Cherry-pick all the commits of
   Locate the Fix Commits in chronological order, with the test commits.
   Resolve each conflict as Cherry-Pick the Commits says.
2. Make a Git worktree for the test branch, with a bundle and a database of
   its own.
3. Build the worktree with `ant all`, in the background.
4. Start the bundle of the worktree. Run the tests of the fix, as Run the
   tests says below.
5. If the change meets a condition of When to run test-plan, run `test-plan`.
6. If a test fails, stop. Do not make the Patcher branch. Report the test,
   the error, and the log lines.
7. If all the tests pass, make the Patcher branch off the same target tag.
   Cherry-pick only the fix commits, as Patch Version Constraints says. Take
   each conflict resolution from the test branch.
8. Check that the two branches differ only in the tests, `bnd.bnd`, and
   `packageinfo`:

   ```bash
   git diff <KEYS>-<target>-test <TICKET>-<target> --name-only |
   	grep -vE "bnd\.bnd$|packageinfo$|[Tt]est" || echo "only tests differ"
   ```

   If the command prints a file, the two branches do not have the same fix.
   Find the cause before you go on.
9. Go on with the compile of Verify, Probe the Customer Build, and Push the
   Branch. These steps use the Patcher branch.
10. At the end, ask the user whether to remove the test worktree.

## Release branch: one branch

A release-branch backport keeps one branch with the tests. Do the steps 2 to 6
above on the backport branch itself, before the pull. The steps 7 to 10 do not
apply.

## Run the tests

The tests of the fix are the test files that the test commits change. List
them with `git diff <ee-remote>/<target>..HEAD --name-only` in the worktree.

- An integration test: `<gradlew> testIntegration --tests <TestClassName>`,
  from the module root.
- A unit test: `<gradlew> test --tests <TestClassName>`, from the module root.
- A Playwright spec: `yarn test <test-file-path>`, from
  `modules/test/playwright`.

If a test also fails on
the target without the fix, it is not a failure of the backport. Prove it with
a run on the target, and tell the user.

## When to run test-plan

The Required block of `test-plan` holds the tests that the branch changes, so
the tests of the fix again. Its value is the Selected block: the tests of other
code that calls the changed code on the release. Run `test-plan` only if one of
these conditions is true:

- A cherry-pick had a conflict, or you adapted a hunk by hand. The code on the
  release then differs from master, so the master tests of the fix do not
  prove it.
- The fix changes an API module, `portal-kernel`, `portal-impl`, a shared
  service, or a base class.
- The fix registers an upgrade process.

If no condition is true, skip `test-plan`. The progress line says why:
`Step 6/12 Run test-plan: skipped, one module, no conflict`.

## Run test-plan against the target

`test-plan` compares the branch against `master`. On a backport branch, that
gives the full difference between master and the release. When you run it for
a backport:

- Run it in the worktree of the test branch.
- Use `<ee-remote>/<target>` as the base in each place where the skill says
  `master`, for example `git diff <ee-remote>/<target>...HEAD --name-only`.
- Do not build the bundle again. Step 3 built it already.
- Check the script header. Its commit count must be the count of the backport
  commits. If it is larger, the base is wrong.
