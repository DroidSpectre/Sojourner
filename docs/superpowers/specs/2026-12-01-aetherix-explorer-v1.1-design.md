# Aetherix-Explorer v1.1 design

Date: 2026-12-01

## Intent

Make Sojourner's deletion reversible and add file viewing through installed Android apps. The user wants the normal delete path to be:

`Delete → confirm → move to Trash → Recycle Bin → Empty Trash → confirm → permanent delete`

Items too large or on a different volume for a cheap move should warn that the only available action is permanent delete. The user also wants a hidden-files toggle, Android-default file viewing, and the five deferred v1 minors resolved.

Version: `1.1.0`, `versionCode=2`.

## Goals

- All ordinary deletes go to an app-owned Trash first.
- Only Empty Trash, Delete forever from Trash, or an explicit oversized-item warning can permanently delete.
- Recycle Bin is a real browseable location showing trashed items and their original paths.
- Restore from Trash returns items to their original location.
- Hidden files can be shown or hidden with a persisted toggle.
- Tapping a file opens it with an installed Android app via `ACTION_VIEW`.
- Resolve every deferred minor from v1.
- Save an exact source snapshot with every versioned APK so no release can be
  rebuilt from the wrong tree or lose prior work.
- Rename the user-visible title from `Wayfarer` to `Sojourner` in strings, docs,
  build-script install text, and audit assertions.
- Keep the no-Gradle build, Java 7-style source, framework-only dependency posture, and local-only scope.

## Non-goals

- Built-in PDF, DOCX, text, image, or archive viewers.
- Archive extraction, file editing, hex viewing, or media playback controls.
- Search, sort controls, move/cut, multi-select, or undo beyond Trash.
- LAN, Bluetooth, cloud, server, pairing, or remote files.
- Root access or other apps' private data.
- Google Play release infrastructure.

## Constraints

- Package remains `com.aetherix.explorer`; app title remains `Sojourner`.
- No lambda expressions and no diamond operators.
- No AndroidX or third-party runtime libraries.
- Trash metadata uses a pure-Java `TrashIndex` codec so it can be tested on a JVM;
  no Android JSON stubs in tests.
- Keep `minSdkVersion=26`, `targetSdkVersion=35`, `MANAGE_EXTERNAL_STORAGE`, legacy permissions, and the local-only permission gate.
- Build remains aapt2 + javac + D8 + zipalign + apksigner.
- Each build publishes `<tag>-source.tar.gz` beside `<tag>.apk` in the same
  versioned release directory, with both entries in `SHA256SUMS`. Earlier
  release directories are never modified or overwritten.
- The debug keystore remains for development; public signing is a later gate.

## Approaches considered

### Trash

1. **App-owned Trash (chosen).** Store deleted items under
   `/sdcard/Android/.Trash/com.aetherix.explorer/` with a JSON index recording
   original paths. Safe, self-contained, and works with the existing Recycle Bin
   rail icon.
2. **Write into Samsung's `.Trash` directly.** Rejected: the observed directory
   contains vendor-owned subdirectories such as `com.sec.android.gallery3d/`
   and is not a general-purpose API.
3. **App-private Trash.** Rejected: less visible, harder to manage with All-files
   access, and does not match the Recycle Bin location model.

### Viewing

1. **Android default apps via `ACTION_VIEW` + own content provider (chosen).**
   Handles images, PDFs, DOCX, text, ZIP, and anything else an installed app
   supports. No custom parsers or dependencies.
2. **Built-in text/image viewers with fallback.** More code and maintenance;
   still cannot cover PDF/DOCX well.
3. **Full embedded viewer suite.** Too large for this revision and conflicts
   with the framework-only constraint.

### Hidden files

1. **Persisted toolbar/path-row toggle (chosen).** A `Hidden: off/on` button
   in the path row, stored in SharedPreferences.
2. **Overflow menu.** No existing menu system; more UI plumbing.
3. **Always show hidden.** Rejected by user request.

## Design

### Trash storage

Create:

```text
/sdcard/Android/.Trash/com.aetherix.explorer/
  index.tsv
  <item-id>/
  <item-id>.<ext>
```

`index.tsv` is a pure-Java line format parsed by `TrashIndex.java`, with
Base64-escaped name and original-path fields. Each record contains:

- `id`: generated unique id.
- `name`: display name.
- `type`: `file` or `dir`.
- `originalPath`: absolute path before deletion.
- `trashedAt`: milliseconds.
- `size`: recursive size for directories, `File.length()` for files.
- `storageId`: internal or removable volume identifier.

`TrashIndex` is a separate framework-free class so `TrashIndexTest.java` can
round-trip records on a JVM. `FilesPage` uses it for all Trash metadata.

Move within the same filesystem using `File.renameTo` / `Files.move` where possible. If source and trash root are on different volumes or the item is over the size limit, show the oversized warning instead of moving.

Size limit: **100 MiB** or different `File.getStore()` identity. Directory size is
a recursive sum that skips symlinks and unreadable children. Empty Trash uses the
same sizing method for its total. This is a builder call; changing the threshold
does not change the design structure.

### Delete flow

`deleteSelected()` behavior depends on location:

- In Trash: offer `Restore`, `Delete forever`, `Cancel`.
- Elsewhere:
  - if protected path, reject as v1;
  - if item qualifies for trash, show `Delete?` confirm, then move to Trash;
  - if oversized/cross-volume, show `Permanent delete?` warning with `Cancel` and `Delete forever`.

`Empty Trash` is a new action visible only in the Recycle Bin location. It shows a non-dismissable confirmation naming the item count and total size before permanent deletion.

`Restore` moves the item back to `originalPath`, recreating parent directories. If a name conflict exists there, reuse the existing `Rename / Replace / Skip / Cancel` dialog.

Trash metadata ordering is index-first for delete-to-Trash: write the record,
move the item, then remove the record if the move fails. A failed index write
blocks the move. Restore verifies and rewrites the index after moving the item;
if the index rewrite fails, report the error and do not claim success. A corrupt
index blocks Restore, Delete forever, and Empty Trash in addition to new
delete-to-Trash operations. Failed metadata writes are always reported.

### Recycle Bin location

The rail's Recycle Bin points at the app-owned Trash root. Listing shows trashed item names plus original path and trash date in the meta line. The trash index is treated as internal metadata and is never shown as a user file, even when hidden files are enabled.

The `Open` action is disabled for trashed folders; users restore first. `Details` shows original path, trash time, and size.

### Hidden files

- Add `showHidden` boolean loaded from SharedPreferences `sojourner_prefs`.
- Add a `Hidden: off/on` button in the path row beside the path text.
- `listEntries(Location, String, boolean includeHidden)` filters only for display.
  The page passes `showHidden`; `copyTree` passes `true` so hidden files are never
  silently dropped from a copy.
- When on, hidden files appear in every local location except Trash metadata.
- Toggle persists across restarts.
- Hidden state does not apply to the Trash index file.

### File viewing

Add a minimal `SojournerFileProvider extends android.content.ContentProvider`:

- Authority: `com.aetherix.explorer.files`.
- Manifest provider: not exported, `grantUriPermissions=true`; temporary Uri
  grants still allow `ACTION_VIEW`.
- URI form: `content://com.aetherix.explorer.files/<encoded absolute path>`.
- `openFile` opens with `ParcelFileDescriptor.MODE_READ_ONLY`.
- `getType` uses `MimeTypeMap` with `*/*` fallback.
- `query` supports `OpenableColumns.DISPLAY_NAME` and `OpenableColumns.SIZE`.
- Verify canonical path is inside an allowed root: shared storage, `/storage/*`, or Trash root. Reject traversal and unknown paths.
- No write access through the provider.

Add `viewSelected()`:

- Trigger: double-tap a file, or a new `View` action for selected files.
- Build `Intent.ACTION_VIEW`, set type from `MimeTypeMap`, add
  `FLAG_GRANT_READ_URI_PERMISSION`, and resolve an activity.
- If no app can open it, toast `No app can open this file` and keep selection.
- Never expose raw `file://` Uris.

Zip/archive, PDF, DOCX, text, and images are handled by whatever the device has installed. Sojourner does not inspect content.

### Deferred v1 minors

- Back/Forward clear both `selected` and `selectedType`.
- `copySelected()` verifies the clipboard source still exists before creating a Clipboard.
- Folder copy progress becomes cumulative across all files and shows `file n of m`.
- Build script excludes `*.keystore` from the source archive.
- Audit script separates fixed-string `absent()` from regex `absent_re()`.

### Files to add or modify

- Modify `FilesPage.java`: trash operations, hidden toggle, viewing action, minor fixes.
- Add `SojournerFileProvider.java`.
- Add `TrashIndex.java` as a pure-Java metadata codec.
- Modify `MainActivity.java` only if provider initialization or extras require it.
- Modify `AndroidManifest.xml`: add provider declaration.
- Modify `Ui.java` only if a small toggle/icon helper is needed.
- Modify `scripts/build-apk-nogradle.sh`: keystore exclusion.
- Modify `tests/audit-port.sh`: v1.1 checks and new modes.
- Add `tests/TrashIndexTest.java` or equivalent JVM test for metadata round-trip.
- Modify `docs/MANUAL_TEST_CHECKLIST.md`.
- Update `README.md` and `next-version.properties`/manifest version.

## Verification

- JVM test for trash index add/remove/restore-round-trip behavior.
- FileOpsTest still passes.
- Full audit with new v1.1 checks.
- Build produces `Aetherix-Explorer-v1.1.0+2.apk` with badging showing code 2/name 1.1.0.
- Release directory contains `Aetherix-Explorer-v1.1.0+2.apk`,
  `Aetherix-Explorer-v1.1.0+2-source.tar.gz`, `INSTALL.txt`, and `SHA256SUMS`,
  and `sha256sum -c` passes.
- The v1.0.0+1 release directory is unchanged.
- Manual checklist covers:
  - delete file/folder → confirm → appears in Recycle Bin;
  - restore to original path, including conflict choices;
  - empty Trash confirmation and permanent delete;
  - oversized/cross-volume warning;
  - hidden toggle persistence;
  - open image/PDF/text/ZIP via installed app;
  - no-app case toast.

## Decisions made here

- User-visible title is renamed to `Sojourner`; package and project directory are unchanged.
- Trash root is `/sdcard/Android/.Trash/com.aetherix.explorer/`.
- Trash metadata is `index.tsv` handled by a pure-Java `TrashIndex` codec, not Android JSON.
- Hidden filtering is display-only; copy operations always enumerate hidden files.
- Directory size is a recursive sum that skips symlinks and unreadable children.
- Size/cross-volume warning threshold is 100 MiB and different `File.getStore()` identity.
- Corrupt or unwritable index blocks all Trash operations; delete-to-Trash writes the record first and rolls it back if the move fails.
- Trash listing is flat; trashed folders are restored before browsing.
- Viewer uses Android defaults only, through a minimal framework `ContentProvider`.
- Hidden toggle lives in the path row and persists in SharedPreferences.
- v1.1 version is `1.1.0+2`; its exact source snapshot is archived with the APK,
  and previous release directories remain immutable.

## Risks

- Some OEM file managers may not show Sojourner's app-owned Trash; Sojourner's own Recycle Bin location is authoritative.
- Cross-volume trash moves can fail; the warning path must not leave partial items.
- Missing target apps produce a clear toast rather than a silent failure.
- Content-provider path validation is security-sensitive and needs tests.
- Trash index corruption must fail closed: report error and never permanently delete on a corrupt index.
