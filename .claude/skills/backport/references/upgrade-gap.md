# When the Next Upgrade Number Is Not Free

A part of `upgrade-process.md`. Read it if master already uses the next micro of the target, or if several processes must share one number.

## The Old "Gap" Trick Is Luck, Not A Mechanism

Release branches q1 and q2 put all seven of their backports in 38.2.4 through 38.2.10, which works only because master happened to jump 38.2.3 straight to 38.3.0, leaving that micro range free.

Do not rely on it. Master consumed q3's next micro after q3 was cut: q3's merge-base is 2026-08-02, and LPD-98544 took 38.7.7 with a commit date of 2026-08-10. When that happens there is no free micro at all, and every plain three-part number you could pick skips something.

## The Fix: Open A Gap In Master

When master has already consumed the branch's next micro, free that number **on master** rather than squeezing underneath it. Register the occupied version as a `DummyUpgradeProcess` and move whatever held it up one micro, in a pull to master that lands *before* the backport:

```java
upgradeVersionTreeMap.put(new Version(38, 7, 7), new DummyUpgradeProcess());

upgradeVersionTreeMap.put(
	new Version(38, 7, 8),
	UpgradeModulesFactory.create(
		new String[] {"com.liferay.portal.security.audit.router"},
		null));
```

The release branch then registers the plain vacated number, `new Version(38, 7, 7)`. A database that q3 leaves at 38.7.7 skips master's own 38.7.7 on the forward path, and that is safe **only because what now sits there does nothing**. This is why the slot has to become a dummy rather than simply be renumbered away: the skip is real, and the dummy is what makes it harmless.

This is what the database team recommended (2026-08-19), in their words: "what we usually do is move up the upgrade process (converting for example 38.7.7 in a dummy upgrade process) to be able to generate a gap". The pattern is already in master six times (`DummyUpgradeProcess` at 16.0.0, 25.1.2, 29.1.1, 34.1.0, 38.1.0 and 38.2.3), three of them introduced exactly this way:

- `01419cc7afa64` LPD-87577, restored 38.2.3 as a no-op so master would recognise a q1 database's schema version
- `17f16f2e3c38e` LPD-81218, replaced a reverted ERC upgrade with an empty step
- `74dac584ec5ea` LPD-101498, replaced the superseded 34.1.0 DB2 upgrade with a dummy

Five things this commits you to, all of which belong in the report:

1. **The master pull merges first.** Until it does, the release branch's number still collides with a live entry on master, and merging the backport into that window loses the master entry permanently for every customer who upgrades through it.
1. **Two processes must be re-runnable, and you name them both.** The backported one, because it runs again under master's own number on the forward path. And the one you moved up, because a database sitting at *exactly* the vacated version now runs it a second time under the new number. Databases above that version are untouched. Read the moved process rather than assuming: a module `UpgradeModules` entry is gated on that module's own `Release_` row, and the step itself may also be idempotent, which is two independent reasons but only if you check.
1. **Confirm with the team that owns the moved entry.** It is their upgrade taking a new number and a possible second run, and it is almost never the team doing the backport.
1. **It does not scale for free.** The next upgrade backported to that same branch needs the *next* number vacated the same way, so it is one master pull per backport that needs a slot.
1. **It assumes no intermediate release branch.** With a branch between the target and master, the intermediate ones have to be moved up too, which is a much larger change. Confirm the target is the newest release branch before proposing it.

The commit takes the **driving ticket's key**, not a new "create a gap" ticket: all three precedent commits carry the key of the work that needed the gap. File a separate ticket only when the driving one is closed or when the entry being moved belongs to another team, and say which of those applies.

## Rejected: A Qualifier Slot Below Master's Next Entry

`Version` has a fourth component, and `Version.compareTo` negates the comparison when either qualifier is blank, so `38.7.6 < 38.7.7.step-1 < 38.7.7`. That makes `new Version(38, 7, 7, "step-1")` fit between the branch's last version and master's next entry with no master change at all, and it round-trips through `Release_.schemaVersion`, whose pattern allows a qualifier of `[-_\da-zA-Z]+`.

**Do not propose it.** The mechanism works, and it is still banned. `9531a060c603f` (LPD-44331, 2025-11-13) is the commit that introduced the `32.0.0.step-1/2/3` qualifiers, and its own message ends: "Using qualifier since there is no room. Qualifiers won't be allowed for future ones." Master's six qualifier uses are all sub-steps of a single version, no release branch has ever used one for a backport, and the database team rejected it again on 2026-08-19 in favour of the gap above.

Keep the ordering fact itself, since it is what makes the forward-path loss visible when you are working out what a candidate number would skip. `schema.py`'s `compare` implements `Version.compareTo` including that negation, and it was checked against the compiled class rather than against a reading of it: 16 pairs covering equality, each numeric component, blank against qualifier both ways and two qualifiers, 0 mismatch, on 2026-09-22. Rerun that check if the class changes:

```bash
R=<repo>
CP="$R/portal-kernel/classes:$R/modules/core/petra/petra-string/build/tmp/jar/com.liferay.petra.string-*.jar"
# a harness calling Version.parseVersion(a).compareTo(Version.parseVersion(b))
D=$(mktemp -d)   # write VT.java in it
javac -cp "$CP" -d "$D" "$D/VT.java" && java -cp "$CP:$D" VT 38.7.7.step-1 38.7.7
rm -r "${D:?}"
```

## Bundling Several Processes Into One Version

`upgradeVersionTreeMap.put` takes varargs, so a whole block can share one slot. This is what fix-pack branches do, and it is the clean answer when several upgrades must land together but only one slot is available:

```java
upgradeVersionTreeMap.put(
	new Version(38, 2, 4), new UpgradeAssetEntryPublishDate(),
	new LayoutStagingExternalReferenceCodeUpgradeProcess(),
	new LayoutDuplicateExternalReferenceCodeUpgradeProcess());
```
