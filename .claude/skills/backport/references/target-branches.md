# Choose the Target Branches

Backport a fix only to master and to the branch of the client version.
Do not backport it to the branches between them.

- If master has the defect, put the fix on master first.
- Put the fix on the release branch of the client version. For a client on
  2025.q1.22, this is `release-2025.q1`. The fix then goes into each later
  patch of that branch.
- Do not put the fix on the branches between the client branch and master.
- Each Q1 release is LTS. LBM accepts a Q1 branch while it is in Premium
  Support. To check that a branch is supported, look for new BPR tickets on
  it in Jira.
- Before you backport to a release branch, check that the release is open.
  A release with no new patch tag for 60 days is closed. Fetch its tags with
  `git fetch --no-tags <ee-remote> 'refs/tags/<YYYY.qN>.*:refs/tags/<YYYY.qN>.*'`,
  and read the date of the newest one with `git log -1 --format=%cs <tag>`.
  The bot closes a backport pull to a closed release ("Unsupported base
  branch"), and the release team discards the BPR. If the release is
  closed, do not backport: the client must update to an open release.
- Also make a patch for the client version through Patcher Portal. The fix on
  the release branch goes only into the next patch.
