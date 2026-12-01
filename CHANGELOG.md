# Changelog

## v1.1.0+2 — 2026-12-01

- Renamed the user-visible app from Wayfarer to Sojourner; package remains
  `com.aetherix.explorer`.
- Added app-owned Trash at
  `/sdcard/Android/.Trash/com.aetherix.explorer/` with `index.tsv` metadata.
- Delete now moves confirmed items to Trash; permanent deletion requires
  `Delete forever` or `Empty Trash`, each with its own confirmation.
- Added Restore with Rename/Replace/Skip/Cancel conflict handling.
- Added 100 MiB and cross-volume permanent-delete warnings.
- Added persisted Hidden files toggle; copy operations always include hidden
  files regardless of display state.
- Added Android-default file opening through a read-only, non-exported
  framework ContentProvider and temporary Uri grants.
- Fixed cumulative copy progress, stale selection type, stale clipboard source,
  keystore inclusion in source archives, and audit helper consistency.
- Final review fixed exported-provider permission escalation, worker-thread UI
  refresh, unwritable-index destructive flows, non-atomic index writes, and
  provider double-decoding.
- Each versioned release now contains the APK, exact source snapshot,
  `INSTALL.txt`, and `SHA256SUMS`; earlier release directories are immutable.

## v1.0.0+1 — 2026-12-01

- Initial standalone local-only file explorer ported from LatchKey's Files page.
- Single-pane explorer with local locations, breadcrumbs, selection, copy/paste,
  recursive folder copy/delete, paste conflict choices, and confirmations.
- No Gradle build with APK/source/checksum publication.
