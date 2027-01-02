# Conflicts of a Cherry-Pick

Read it at the first conflict.

Conflicts are expected for BPR backports - that failure is why the manual backport exists. When one occurs, resolve each hunk: read both sides against the original master change, and keep the intent of the fix. Do not stop at each conflict. Record it, continue, and create the branch. Then report all the conflicts together at the end, so the user decides on the finished branch. For each conflict, give:

- the commit and the file,
- each ticket that caused it, with its title and its URL,
- what that ticket does, and why the patch does or does not need it,
- the resolution, as the diff from the target's file to the resolved file.

If a conflict is ambiguous, resolve it the most conservative way. Then mark it as open in that report. Also report each regression that the fix causes on the target, with the master commit that corrects it.
