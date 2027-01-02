# The Schema Version of a Module Upgrade

Applies when the fix registers a step in the upgrade step registrator of a module. Do not read `upgrade-process.md` for it: that file and `schema.py` are about the portal schema.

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

If a database already has a wrong number, read `references/module-schema-wrong-number.md`.

- Do not use a new number in a patch. The next release does not know it, and the upgrade stops.
- Do not use the number of master if master has other steps below it that the target does not have. The database then skips those steps on the next upgrade, and it never gets their columns.
- Copy the class from master with its package name. Then the file is identical to master.
- The correction runs a second time on the next release, at the number of master. It must change nothing on that run.
- A database that already passed the last step of the release does not get the correction from the patch. Say so, and ask which databases are past it.

## Check the Number Against Each Later Version

Do this before the push, for each number that you consider:

```bash
python3 <skill-dir>/module-schema.py \
	--from <target> \
	--module <path of the -service module> \
	--number <version> \
	--remote <ee-remote>
```

It reads each later released tag, each release branch, and master. It takes about 5 seconds for 20 versions.

| Result | Meaning | What to do |
| --- | --- | --- |
| `PASS` | the database gets to the version that the release needs | nothing |
| `STOPS` | the next upgrade of the customer stops | use a different number, or add an empty step to that branch |
| `SKIPS` | the upgrade ends, but the database never gets the named step | use a lower number |
| `CHECK` | the script cannot decide | read the registrator. If the release needs a lower version, an upgrade to it is a move to an older schema: tell the user |

**Each later version must show `PASS`.** A released tag cannot change: if a tag shows `STOPS`, the customer must skip that version. Name these versions in the report. Run the script again directly before the delivery, because a release can appear in the meantime.

The script proves the path, not the steps. To run the real upgrade, read `references/module-schema-test.md`.
