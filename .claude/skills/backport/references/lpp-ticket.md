# The Ticket Is an LPP

Read it if the input is a customer ticket (LPP).

**When given an LPP**, the target is its Affects versions in lowercase (`2026.Q1.12` gives `2026.q1.12`). Find its LPD fixes in three places, and say where each key came from:

- its `is fixed by` links,
- the LPD keys in its description and comments,
- the fixes of each LPP that it links to (a similar case).

Then list the backport branches that exist already: `git ls-remote <remote> 'refs/heads/*<target>'`, and keep each branch whose name has one of the keys.
