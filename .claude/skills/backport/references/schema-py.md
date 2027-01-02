# The `schema.py` Script

The arithmetic half of `upgrade-process.md` is one call. It parses each ref's registry, orders the versions the way `Version.compareTo` does, and prints what a database would skip on every forward path, so the choice is made against a computed list rather than by eye over a 151-entry file:

```bash
python3 <skill-dir>/schema.py \
	--ref <lowest-release-branch> ... --ref <ee-remote>/master \
	--candidate <version>
```

It decides nothing and writes nothing. The number, the re-runnability check, whether a gap in master is needed and who owns an entry that would move all stay in its Report Before Pushing section.
