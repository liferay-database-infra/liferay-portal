# Backport a New Module

A part of `lbm-rules.md`. Read it if the backport adds a module.

A new module cannot simply be added to a release branch, because the version ordering runs the other way from the branch ordering: the **lowest-ranked branch must hold the lowest version and master the highest**, so that new methods can keep being added on master. A module that already exists further up has therefore already taken the low numbers.

The documented example is Portal-Workflow-API, which sat at 1.0.0 on 7.1.x and 2.0.0 on 7.2.x. Adding it to 7.0.x at 1.0.0 was impossible, since 1.0.0 was taken. The fix renumbered every branch at once: 3.0.0 on 7.0.x, 4.0.0 on 7.1.x, 5.0.0 on 7.2.x, 6.0.0 on master.

Two ways out, in order of preference:

1. **Do not add the module.** Rework the fix to avoid it, which is nearly always the cheaper answer.
1. **Land it on every affected branch at once**, doing the semver work as one coordinated change: bump the major versions on all of them, **master included**, starting from the lowest version on the lowest-ranked branch, then confirm the OSGi import requirements are all satisfied.

Option 2 deliberately introduces major bumps, which the API policy above rejects by default, so it needs explicit sign-off before you start. Raise it rather than assuming it will be waved through.
