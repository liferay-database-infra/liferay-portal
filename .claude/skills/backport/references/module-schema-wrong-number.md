# A Wrong Module Number Is Already Out

A part of `module-schema.md`. Read it if a customer or a database already has a number that a later release does not know.

## A Patch With an Unknown Number Is Already Out

Ask first if a database ran the upgrade with it. Until the answer, ask the customer to wait.

- No database ran it: replace the patch. Nothing else is necessary.
- Only a test copy ran it: replace the patch, and discard the copy.
- A real database ran it: replace the patch, and set the `schemaVersion` of that one `Release_` row back to the last number that the later releases know. Do this only if the correction can run again. It is a manual change of a customer database, so the owner of the upgrade must approve it, and it needs a backup and stopped nodes.
