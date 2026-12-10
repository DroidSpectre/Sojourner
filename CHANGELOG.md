## v1.7.1+13 — rebuild with LICENSE/NOTICE + GitHub README

Apache-2.0 licensing pack, hardened `.gitignore`, SDK tools untracked. No feature change vs v1.7.0+12.

# Changelog

## v1.7.0+12 — 2026-12-02

- Recycle Bin now also lists device trash found under `.Trash` directories, so
  other apps' bins are visible alongside Sojourner's indexed Trash.
- Device-trash entries are read-only; Restore, Delete forever, and Empty Trash
  still affect only Sojourner's own `index.tsv` Trash.
- Added `v170` audit pins for device-trash discovery and read-only guards.

## v1.6.0+11 — 2026-12-02

- Rail icons now always open their own home path; breadcrumb navigation no longer
  carries over when switching locations.
- Rail width, icon size, and labels adapt to the available screen width; rail
  order is MainStorage, Downloads, Images, Recycle Bin, removable volumes,
  Settings.
- Top tool buttons share the available width instead of overflowing the screen.
- Added `v160` audit pins for rail home reset, adaptive sizing, and rail order.

## v1.5.1+10 — 2026-12-02

- Fixed paste/restore conflict dialogs that showed no choices and could not be
  dismissed with Back: Android only attaches a dialog's item list when no message
  is set, so the explanation now lives in a custom title and Back/outside cancels.
- Added a `dialogs` audit regression pin for message-plus-items dialogs.

## v1.5.0+9 — 2026-12-02

- Replaced SAF-only removable storage with direct volume discovery through
  `getExternalFilesDirs()` and `StorageManager.getStorageVolumes()`, covering SD
  cards and USB OTG when All-files access is granted.
- Kept a SAF document-tree fallback, preferring a removable-volume-targeted
  `createOpenDocumentTreeIntent()` where available.
- Added Settings rows for All-files (direct) access and SAF removable grant status.
- Added a pure removable-root path helper with JVM tests.
- Hardened audit checks against hardcoded volume UUID paths and raw `/storage`
  scans; restored historical v1.4/v1.4.1 release pins.

## v1.4.1+8 — 2026-12-01

- Fixed removable SD grant flow: Android rejects the card root, so Sojourner now
  instructs the user to create/select a subfolder and rejects root tree URIs.
- Added single-file GZ/BZ2/XZ decompression.
- Deleted temporary files created when opening archives from SAF storage.
- Added Overwrite/Skip/Cancel choice for archive extraction conflicts.

## v1.4.0+7 — 2026-12-01

- Added real removable SD card access through a persisted SAF document tree,
  with browsing, file copy in/out, delete, and Settings grant/clear controls.
- Added long-press multi-select with bulk Copy, Move, Delete, Share, Select all,
  and Archive actions.
- Added archive browsing and extraction for ZIP, TAR, GZ, BZ2, XZ, and RAR.
- Added archive creation for ZIP, TAR, and TAR.GZ.
- Added pure-Java archive libraries with license notices and no native code.
- Added traversal, symlink, entry-count, uncompressed-size, and ratio limits.

## v1.2.3+6 — 2026-12-01

- Added a Sort button next to Refresh with nine modes: No Sort, Name ▲/▼,
  Size ▲/▼, Date ▲/▼, and Type ▲/▼.
- Sort selection applies immediately, persists, and works in List, Grid, and
  Trash views.

## v1.2.2+5 — 2026-12-01

- Fixed breadcrumb order: root→current chips with the view scrolled right, so
  the current folder is on the right and ancestors are revealed by scrolling
  left.
- Fixed Settings button layout: horizontal rows and standalone full-width
  buttons now have proper spacing; Hidden, Clear clipboard, permission, and log
  buttons are visible.
- Fixed file viewing by removing the resolver pre-check and handling
  `ActivityNotFoundException` around `startActivity()`.
- Added Save, Share, and Copy actions for the activity log alongside Clear.

## v1.2.1+4 — 2026-12-01

- Settings clipboard viewer now shows item type in addition to name and source.
- Fresh launcher starts reset the Settings pane state, while theme/view-mode
  recreate still restores it.

## v1.2.0+3 — 2026-12-01

- Reversed breadcrumbs into compact text-fitting chips; current folder is
  anchored at the left and ancestors are revealed by scrolling right.
- Added Settings rail item with three themes (Teal default, Purple, Amber),
  List/Grid view switching, hidden-files toggle, permission status, clipboard
  viewer/clear, and activity-log view/clear.
- MainStorage now resolves through `Environment.getExternalStorageDirectory()`
  instead of a hardcoded path.
- Added in-app activity log with named user/app/system events and errors; no
  key logging, no key content, no file contents.
- Clipboard remains in-app only and is consumed after a successful paste.
- Added Grid view with framework-generated thumbnails and a bounded cache.
- Added versioned source/APK release pairing and excluded git metadata from
  source archives.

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
