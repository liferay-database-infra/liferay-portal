# A Fix With No Master Commit

If the defect is only on a release branch, write the fix on that branch.
There is no master commit to cherry-pick.

- Find the branches that have the defect. Read the code on master and on each
  `<ee-remote>/release-*` branch. Show the lines that prove it for each branch.
- Branch off the release branch, and name the branch `<TICKET>-<target>`.
- LBM calls this a "unique fix". The Closed rule (Hard Rejects in `lbm-rules.md`) does not apply
  to it, so the pull can go while the ticket is open.
- Make the patch for the client version from the same commits.

Example: LPD-111354, on 2026-10-22. Only 2023.q3 to 2025.q1 share one segments
experience between the draft and the page. The client was on 2025.q1.22, so
the fix went on `release-2025.q1` only, and master did not get it.
