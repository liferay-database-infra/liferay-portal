# LBM Rules for an Upgrade Backport

A part of `lbm-rules.md`. Read it if the backport has an upgrade step.

- **Upgrade changes.** Touching upgrade classes labels the pull and the BPR tickets, for ER team investigation, as potentially heavy.
- **Upgrade post-review.** The Upgrade team is notified and the ticket gets `pt-upgrade-review`. Expect the schema-version choice to be questioned, so put the reasoning in the PR description rather than waiting to be asked.
- **Schema version changes.** Changing `release.schema.versions` in `@Reference` targets can produce fix packs that cannot be reverted.
- **New modules.** Avoid backporting one, since its semantic versioning collides with the upper branches. See `lbm-new-module.md`.
- **Reindexing.** If the change forces customers to reindex, it is treated as heavy and shelved to the upcoming service pack, or flagged Important.
- **Rolling restart.** Touching rolling-restart-related classes moves the pull to the next SP shelf.
