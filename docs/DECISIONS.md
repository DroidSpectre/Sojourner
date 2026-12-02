# Decisions and deferred work

This file records decisions made during implementation and review. It is the
authoritative record because this project has no git history for earlier
sessions.

## v1.7 decisions

- Device trash is discovered from the same `.Trash` candidates LatchKey uses,
  but Sojourner's own indexed bin stays at
  `/sdcard/Android/.Trash/com.aetherix.explorer/` for writes.
- Other apps' trash entries are displayed read-only. Restore, Delete forever,
  and Empty Trash never modify a foreign bin; the read-only guard is at the
  selection boundary in the Trash actions.
- The device listing is bounded (200 entries, depth 4) and skips Sojourner's own
  bin, index files, `.nomedia`, the legacy marker, and symlinks.

## v1.6 decisions

- Rail navigation works on a copy of the `Location`, so breadcrumb traversal
  never overwrites a rail item's home path; tapping a rail icon always opens
  `defaultPath`.
- Rail width scales with available screen width (78–104dp), and icon size scales
  with the rail, instead of a fixed 78dp/20dp column.
- Top tool buttons use layout weight to fill the row; no fixed 44dp buttons, so
  all six fit on narrow screens.
- Rail order is MainStorage, Downloads, Images, Recycle Bin, removable volumes,
  Settings. BT/LAN pairing shown in older notes remains deliberately out.
- Device-wide trash from other apps is postponed; only Sojourner's app Trash is
  shown in Recycle Bin for this version.

## v1.5.1 decisions

- The conflict-dialog fix got a new version (`1.5.1`, `versionCode=10`) instead of
  republishing `v1.5.0+9`: version codes never repeat and earlier release
  directories stay immutable.
- `v1.5.0+9` remains the historical release; `v1.5.1+10` is the test candidate.
- The accidental overwrite of `v1.5.0+9` was repaired from the committed pre-fix
  tree with the same keystore; its dex matched the original byte-for-byte, and
  only the archive/signature metadata changed.

## v1.5 decisions

- Removable roots are derived from public APIs, never guessed from raw
  `/storage/*` scans or hardcoded volume UUIDs.
- Direct access uses All-files permission; SAF remains a fallback for volumes
  that cannot be opened directly and for restricted OEM behavior.
- SAF grants prefer `StorageVolume.createOpenDocumentTreeIntent()` on API 29+,
  falling back to `ACTION_OPEN_DOCUMENT_TREE`.
- The SAF rail item is shown when direct volumes are unavailable; a second SAF
  item alongside working direct volumes would be redundant.
- Settings keeps All-files (direct) access and the SAF grant as separate rows;
  together they show direct, SAF, or not-granted removable state.
- Root tree URIs are still rejected; users select a subfolder such as `Sojourner`.
- Conflict dialogs put their explanation in a custom title and keep `setItems()`
  message-free: Android's `AlertController` only attaches the item list when no
  message is set. Back/outside now dismisses as Cancel instead of leaving a
  non-cancelable dialog with no visible choices.
- `FilesPage.protectedPath()` keeps `/storage` and `/storage/emulated` as a
  deny-list guard, so the audit checks for hardcoded volume UUID literals and
  raw `new File("/storage")` scans instead of any `/storage/` text.
- Historical release pins in the audit were restored to their own immutable
  v1.4/v1.4.1 artifacts; current-version pins point at v1.5.0+9.

## v1.4.1 decisions

- SAF grant requests now explain that the SD card root is forbidden and guide
  the user to select a subfolder.
- Root tree URIs are rejected and not persisted.
- Single-file GZ/BZ2/XZ archives are supported via streaming decompressors.
- SAF-materialized archives are deleted when the archive handle closes.
- Archive extraction conflicts prompt Overwrite / Skip / Cancel.

## v1.4 decisions

- Removable SD uses a persisted SAF document tree; raw `/storage/*` scanning was
  removed.
- Multi-select is long-press based and drives bulk Copy/Move/Delete/Share/Archive.
- Archive libraries are pure Java jars; no native libraries are bundled.
- ZIP/TAR/TGZ creation uses stream-based writers; RAR and 7z creation are out.
- Archive extraction uses a typed destination path.
- Existing entries are skipped during bulk archive extraction rather than
  prompting per entry.

## v1.2.3 decisions

- Sort button sits immediately after Refresh and opens a nine-option radio
  dialog matching the user's screenshot.
- Default sort remains Name ▲ to preserve existing behavior.
- Named sorts keep folders first; No Sort preserves raw filesystem/index order.
- Sort selection applies immediately and persists under `sojourner_prefs/sort_mode`.

## v1.2.2 decisions

- Breadcrumbs render root→current and start scrolled right; current folder is
  on the right and ancestors are revealed by scrolling left.
- Settings uses separate row/full button helpers so standalone buttons are
  visible and spaced.
- File viewing uses direct `startActivity()` with `ActivityNotFoundException`;
  no resolver pre-check.
- Activity log offers all three export actions: Save to Downloads, Share via
  Android, and Copy as text.
- Text clipboard use is limited to the log Copy action; the in-app file
  clipboard remains isolated.

## v1.2 decisions

- Breadcrumbs render current-folder-first with compact text-fitting chips.
- Settings is a rail item with themes, view mode, hidden toggle, permission
  status, clipboard viewer/clear, and activity-log view/clear.
- Themes are Teal (default), Purple, and Amber; selection persists.
- MainStorage resolves through `Environment.getExternalStorageDirectory()` with
  no hardcoded path.
- Clipboard remains in-app only and is consumed after a successful paste.
- Activity log stores named metadata events only: no key logging, key content,
  file contents, or credentials.
- Current folder, active pane, and pending clipboard survive Activity recreate;
  navigation history does not.
- Grid view uses framework thumbnails decoded off the UI thread with a bounded
  cache.
- v1.2.1 fixed the two deferred minors: clipboard viewer shows item type, and
  fresh launcher starts reset the Settings pane state while recreate still
  restores it.

## Project decisions

- Direct port of LatchKey's Files page was chosen over a clean-room rewrite or
  shared library extraction.
- Package is `com.aetherix.explorer`; project directory remains
  `Aetherix-Explorer`.
- User-visible title changed from Wayfarer to Sojourner to avoid an existing
  shopping app name collision.
- Build remains Gradle-free and framework-only: no AndroidX or third-party
  runtime libraries.
- minSdk is 26 with legacy storage permission fallback; minSdk 30 was rejected.
- v1.1 uses a dedicated debug keystore for development; public signing is a
  later gate.

## Trash decisions

- Trash root is `/sdcard/Android/.Trash/com.aetherix.explorer/`.
- Metadata is `index.tsv` handled by a pure-Java `TrashIndex` codec, not Android
  JSON, so it is JVM-testable.
- Delete-to-Trash writes the index record first and rolls it back if the move
  fails.
- Corrupt or unwritable index blocks Restore, Delete forever, Empty Trash, and
  new delete-to-Trash operations.
- Index writes are atomic via temp file plus replace.
- Size warning threshold is 100 MiB or different `FileStore` identity. Directory
  size is a recursive sum that skips symlinks and unreadable children.
- Trash listing is flat; trashed folders are restored before browsing.

## Viewer decisions

- Files open with installed Android apps through `ACTION_VIEW`.
- The provider is non-exported with temporary Uri grants. The earlier exported
  design was rejected as a permission escalation.
- Provider paths are absolute and canonicalized against shared storage and the
  app Trash root. No `file://` Uri is exposed.
- No built-in PDF, DOCX, text, image, or archive viewers are included.

## Audit/tooling rulings

- No git repo existed during v1 implementation, so a manual ledger recorded
  progress instead of SDD git scripts. v1.2–v1.5 work stayed uncommitted until
  the user explicitly requested a commit.
- Android `android.jar` did not expose `File.getStore()`; `Files.getFileStore()`
  is used, and failures fall back to the safe permanent-delete warning.
- The audit helper was split into fixed-string `absent()` and regex
  `absent_re()`.
- `OVERWRITE_RELEASE=1` permits development rebuilds of the current version but
  not changes to earlier release directories.

## Deferred minors

- Trash meta/details omit trash date and size; `Selected:` shows a UUID rather
  than the item name.
- `deleteForeverSelected()` returns silently on a corrupt index instead of
  showing the same toast as other Trash operations.
- The v1 baseline checksum file is in the v1.1 workspace instead of the plan's
  documented v1 workspace path.
- `FileOpsTest` directory-size case is weaker than intended, and
  `TrashIndexTest` lacks a Unicode round-trip case.
- The audit still relies on string-presence checks for some Trash/view
  properties despite JVM tests for codec/path safety.
- v1.4 deferred minors for single-stream compressed files, SAF temp cleanup, and
  archive extraction conflicts were fixed in v1.4.1.

## Reviewer declined-to-judge items

These were deliberately outside the approved scope: built-in viewers, editing,
archive extraction, search/sort/move/undo, remote features, root/private-data
access, Play policy, Java-style details, flat Trash, 100 MiB threshold, stored
sizes, debug keystore password, and cosmetic/internal details.
