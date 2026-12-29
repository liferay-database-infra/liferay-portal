# The Schema Version of a Module Upgrade

Applies when the fix registers a step in the upgrade step registrator of a module. `upgrade-process.md` is about the portal schema. A module works in a different way, and `schema.py` does not read module registrators.

## How a Module Upgrade Finds Its Steps

- The steps make a graph of `from` and `to` versions. The database starts at the `schemaVersion` of its `Release_` row.
- If no step starts at that version, no step runs. If the module needs a higher version, `UpgradeExecutor` stops with `Unable to upgrade <module> to <required> from <current>`. Thus each number that a patch leaves in a database must exist on each later release.
- One `registry.register(from, to, step1, step2)` runs all its steps in order. The version changes only after the last one. If one step fails, all of them run again.
- A database that is already at `to` does not run a step that you add there later.

## Choose the Number

First list the registrator and `Liferay-Require-SchemaVersion` of the target, of each later release branch, of the latest released tag of each one, and of master. A release branch can have steps that no released version has yet.

| Target | Number |
| --- | --- |
| Patch version | Keep the released number. Add the correction as a second step in the last `registry.register` of the release. Keep the step that is there. `bnd.bnd` does not change. |
| Release branch | The next micro. Each later branch and master must know it. If they do not, add it there as an empty step (`DummyUpgradeStep`), and merge those pulls first. |

- Do not use a new number in a patch. The next release does not know it, and the upgrade stops.
- Do not use the number of master if master has other steps below it that the target does not have. The database then skips those steps on the next upgrade, and it never gets their columns.
- Copy the class from master with its package name. Then the file is identical to master.
- The correction runs a second time on the next release, at the number of master. It must change nothing on that run.
- A database that already passed the last step of the release does not get the correction from the patch. Say so, and ask which databases are past it.

## A Patch With an Unknown Number Is Already Out

Ask first if a database ran the upgrade with it. Until the answer, ask the customer to wait.

- No database ran it: replace the patch. Nothing else is necessary.
- Only a test copy ran it: replace the patch, and discard the copy.
- A real database ran it: replace the patch, and set the `schemaVersion` of that one `Release_` row back to the last number that the later releases know. Do this only if the correction can run again. It is a manual change of a customer database, so the owner of the upgrade must approve it, and it needs a backup and stopped nodes.

## Test Each Path

Run each path with the upgrade client on a copy of a database:

1. An old database to the target with the fix.
1. A database with the broken data to the target with the fix. Assert the rows.
1. The same broken data to the target without the fix. It must stay broken.
1. The result of path 2 to the next release with the correction at the number of master. The data must not change.

These errors make a test look good or bad when it is not:

- The broken rows must be in the state that this step repairs. If an earlier step repairs a state, this step does not repair it. Read the `where` of each query before you make the data.
- "The data did not change" proves nothing if no upgrade ran. Read `Completed upgrade process <class>` in the log for each step, and the version before and after.
- A module jar from a branch can fail in a released bundle with `Could not resolve module`. Compile it against the jars of that release.
- If path 1 also passes without the fix, it does not prove the fix. Use path 2.
