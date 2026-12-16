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
5. If a test fails, stop. Do not make the Patcher branch. Report the test,
   the error, and the log lines.
6. If all the tests pass, make the Patcher branch off the same target tag.
   Cherry-pick only the fix commits, as Patch Version Constraints says. Take
   each conflict resolution from the test branch.
7. Check that the two branches differ only in the tests, `bnd.bnd`, and
   `packageinfo`:

   ```bash
   git diff <KEYS>-<target>-test <TICKET>-<target> --name-only |
   	grep -vE "bnd\.bnd$|packageinfo$|[Tt]est" || echo "only tests differ"
   ```

   If the command prints a file, the two branches do not have the same fix.
   Find the cause before you go on.
8. Go on with the compile of Verify, Probe the Customer Build, and Push the
   Branch. These steps use the Patcher branch.
9. Keep the test worktree and the test branch after the push. If Patcher
   needs a change, the tests run there again. Patcher adds the fix in 10
   minutes or less, so wait in the same run. When the user has sent the
   forms, ask the user to confirm that the patch is done and ready in
   Patcher. Only after that, remove the worktree and
   delete the test branch with `git branch -D <KEYS>-<target>-test`. The fix
   is on the Patcher branch, and the tests are on master. A release branch
   does not need this step: its pull has the tests.

## Release branch: one branch

A release-branch backport keeps one branch with the tests. Do the steps 2 to 5
above on the backport branch itself, before the pull. The steps 6 to 9 do not
apply. After the tests, stop the bundle of the worktree. Keep the worktree for
the changes of the review. Remove it when the pull merges.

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
