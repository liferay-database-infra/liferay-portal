# Test a Module Upgrade

A part of `module-schema.md`. Read it before you run an upgrade to test the number or the correction.

## Test Each Path

Run each path with `upgrade_check.sh`. It upgrades a copy of the database with a released bundle, and prints `PASS` or `FAIL`, the steps that ran, and the version before and after. The source database does not change. PostgreSQL only.

```bash
<skill-dir>/upgrade_check.sh \
	<bundle>/liferay-dxp \
	<source database> \
	<symbolic name of the module> \
	<name of this check> \
	<work directory> \
	<module jar with the fix>
```

The jar is optional. The result database is `<source database>-<name of this check>`: use it as the source for the next version. For the last path, run one check for each later quarter, on its latest release. Give each parallel check its own `CHECK_INDEX`, and do not put the work directory on a RAM disk: each bundle copy has some GB.

The paths:

1. An old database to the target with the fix.
1. A database with the broken data to the target with the fix. Assert the rows.
1. The same broken data to the target without the fix. It must stay broken.
1. The result of path 2 to the next release with the correction at the number of master. The data must not change.

These errors make a test look good or bad when it is not:

- The broken rows must be in the state that this step repairs. If an earlier step repairs a state, this step does not repair it. Read the `where` of each query before you make the data.
- "The data did not change" proves nothing if no upgrade ran. Read `Completed upgrade process <class>` in the log for each step, and the version before and after.
- A module jar from a branch can fail in a released bundle with `Could not resolve module`. Compile it against the jars of that release.
- If path 1 also passes without the fix, it does not prove the fix. Use path 2.
