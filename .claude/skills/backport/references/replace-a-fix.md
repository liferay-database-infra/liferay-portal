# Replace a Fix

A part of `patch-version-constraints.md`. Read it if the build of the customer already has a fix that the new one replaces.

In the **Fixes** tab, Type **Patch** is a fix that a person made. Type **Generated** is made by Patcher for a build: it merges all the fixes of the build. Replace only the Patch one. The new build makes its own Generated fix.

1. Read the content of the build from its Generated fix: `git fetch <ee-remote> refs/tags/fix-pack-fix-<fixId>`, then `git log <target>..FETCH_HEAD` and `git diff --stat <target> FETCH_HEAD`. The Tickets List of the new build keeps each key of that fix, also the keys that you did not add.
1. If two fixes change the same files, the new one replaces the old one. Do not put both in the build.
1. After the new fix is Complete, compare its Git Hash with the head of the new branch. If it is the old hash, Patcher used the old fix.
1. After the build, open the module jar of the hotfix, and read `META-INF/MANIFEST.MF`. The versions must be the versions of the release.
