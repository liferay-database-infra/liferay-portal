# Check the Commits Before the First Pick

`liferay/liferay-portal` master and `<ee-remote>/master` move together: the stable job pushes both branches within minutes. Thus a fix that is not on `<ee-remote>/master` is not on `liferay/liferay-portal` master either. Only `brian/master` can have it before them.

**A build commit can carry the keys of tickets that you do not backport.** A build
commit (buildLang, buildService, buildREST, baseline) has the keys of all its source
commits. If the backport takes only some of these keys, do not cherry-pick the build
commit. Run the generator again on the backport branch, and commit the output with the
keys that you backport.

**A `--grep` on one key does not mean those commits stand alone.** The branch the fix shipped
on may have carried several tickets whose commits interleave in the same files, and then the
cherry-pick conflicts on a hunk belonging to a key you are not backporting. Check it before the
first pick instead of reading it out of a conflict: take the files the fix's commits touch and
log those files over the same range for any other key.

```bash
git log <first>^..<last> --format='%h %s' -- <the files the fix touches> |
	grep -vE '^[0-9a-f]+ <TICKET> '
```

Anything that comes back is a neighbour to resolve deliberately. On the `LPD-104529` branch,
LPD-105566 Use the design library group when adding a page from its page template set and
LPD-105567 Reject an unconnected design library page template set when adding a page interleave
inside `SelectLayoutPageTemplateEntryDisplayContext.java` (LPD-105566 at lines 11, 13, 17, 100
and 148, LPD-105567 at 8, 28 and 142), so either one alone lands on a file the other shaped.
Report the neighbours with their titles and let the user choose: backport the dependency too, or
adapt the hunk by hand.

**Backport only what the customer needs.** If a neighbour does not fix a large problem that the
customer has, do not take it. Adapt the hunk by hand on the target's version of the file, and
keep only the change of the fix. Take a neighbour only when one of these is true:

- the fix does not work without it, or
- the fix causes a regression on the target and the neighbour corrects it.

On LPP-65959 NullPointerExceptions During Publishing/Reindexing in Remote Staging envirnoment
(https://liferay.atlassian.net/browse/LPP-65959), on 2026-10-20, LPD-105885 conflicted on
2026.q1.12 with LPD-103697, LPD-104969, and LPD-103446. None of them fixed the customer's
problem, so the conflict was resolved by hand.

**Never backport a story, an epic, or any ticket under one.** Before the first pick, check
each key that you will backport, the fix and each neighbour. Read its `issuetype`, then follow
the `parent` field up to the top. If the key or any level above it is a Story or an Epic, do
not backport it. Tell the user, and adapt the hunk by hand. A Task under an epic is feature work
too, so one level is not enough. On LPP-65959 this kept out:

- LPD-103697 Fix the synthetic ThemeDisplay built by LayoutServiceContextHelperImpl, a
  Technical Task under the Task LPD-103696 Export a site as a static HTML bundle, under the
  epic LPD-88799 Productize "Page statification engine" PoC.
- LPD-104969 Render a page as the guest user without a request through LayoutPreviewRenderer,
  which is part of a story.
