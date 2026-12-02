# Aetherix-Explorer v1.4 design

Date: 2026-12-01

## Intent

Add real removable SD card access, multi-select, and the approved Phase B archive
scope: ZIP create/extract/view, TAR/GZ/XZ extract plus TAR/TGZ create, and RAR
read/extract. This is a foundation release: archive creation depends on
multi-select, and archive operations need a storage abstraction that can read
from both internal files and SAF documents.

Version: `1.4.0`, `versionCode=7`.

## Goals

- Show a real removable SD card location when the user grants SAF tree access.
- Browse, copy out of, copy into, and delete/remove files on the granted SD tree.
- Add long-press multi-select with bulk Copy, Move, Delete, Share, and Archive.
- Add an in-app archive browser/extractor for ZIP, TAR, GZ, BZ2, XZ, and RAR.
- Add archive creation for ZIP, TAR, and TAR.GZ from selected items.
- Keep the build Gradle-free and add only pure-Java jars.
- Preserve Trash behavior for shared storage; treat cross-volume SD deletions as
  permanent with warning.

## Non-goals

- 7z support in v1.4.
- RAR creation; junrar explicitly cannot be used to build a RAR-compatible archiver.
- Built-in document viewers, PDF/DOCX/XLSX/PPTX, WebView, media players, search,
  bookmarks, app manager, or storage analysis. Those remain later phases.
- LAN/BT/cloud/remote features.
- Copying GPL code from other file managers. Only library dependencies and
  behavioral patterns are used.

## Constraints

- Package `com.aetherix.explorer`; title `Sojourner`.
- Java 7-style source: no lambdas, no diamond operators.
- Framework Android APIs plus pure-Java jars only; no AndroidX and no native `.so`.
- minSdk 26, targetSdk 35.
- Build uses aapt2 + javac + D8 + zipalign + apksigner; jars go in `libs/` and
  are added to javac/D8 classpath.
- License notices for all bundled jars ship in the source archive.
- Every version publishes APK + exact source snapshot + `INSTALL.txt` + `SHA256SUMS`.
- No commits unless explicitly requested.

## Root cause: removable SD

Current `removableStorage()` scans `/storage/*` with `File.canRead()`. On the
device, File Manager + sees SD card `13.1 GB / 31 GB`, but Sojourner does not;
LatchKey cannot list `/storage` or `/mnt/media_rw`. All-files access does not
grant reliable raw `java.io.File` access to removable SD roots. Material Files
explicitly relies on DocumentsUI/SAF for external SD access. Therefore v1.4 must
use `ACTION_OPEN_DOCUMENT_TREE` with a persisted URI permission.

## Approaches considered

### Storage backend

1. **Unified DataStore abstraction (chosen).** Local files, SAF documents, and
   archive entries implement one item/operation model. More refactor now, but it
   prevents scattered special cases later.
2. **Add SAF-only branches throughout FilesPage.** Smaller initial change but
   fragile and likely to break copy/delete/archive logic later.
3. **Resolve SAF tree URI to raw `/storage/<uuid>`.** Not reliable across OEMs;
   rejected.

### Archive libraries

1. **zip4j + Commons Compress + junrar (chosen).** Pure Java, good coverage,
   manageable jar size, license-compatible, no native page-size concerns.
2. **7-Zip-JBinding-4Android.** Native, more formats, LGPL, 16KB alignment risk;
   defer.
3. **`java.util.zip` only.** Too limited: no AES, split ZIP, TAR family, or RAR.

## Design

### Storage abstraction

Add these units:

- `DataItem` — id, name, type, size, mtime, backend, meta.
- `DataStore` — `list(parentId)`, `open(id)`, `create(parentId, name, truncate)`,
  `mkdir(parentId, name)`, `delete(id)`, `exists(id)`, `displayPath(id)`.
- `LocalDataStore` — shared storage via `java.io.File`.
- `SafDataStore` — persisted tree URI via `DocumentFile`/DocumentsContract.
- `ArchiveDataStore` — read-only view over an archive handle.

`FilesPage` should operate on `DataItem.id` rather than raw String file paths.
Local IDs remain absolute paths. SAF IDs are document URI strings. Archive IDs
are archive entry names or indices.

### SAF removable SD

- Add rail location `SDCard`.
- If no persisted tree URI exists, selecting SDCard opens
  `ACTION_OPEN_DOCUMENT_TREE`.
- Persist the returned tree URI with `FLAG_GRANT_PERSISTABLE_URI_PERMISSION`;
  store the URI string in `sojourner_prefs/saf_tree_uri`.
- On startup, restore persisted permissions through
  `getPersistedUriPermissions()`.
- SDCard browse uses SafDataStore under the granted tree.
- Copy from local to SAF and SAF to local uses stream copy with progress.
- Move within SAF uses DocumentsContract move where available, else copy+delete.
- Delete in SAF calls DocumentsContract.deleteDocument.
- Trash is shared-storage-only. Deleting an SD item shows the existing
  cross-volume permanent-delete warning.
- Add a Settings row to clear/re-grant the SD tree permission.

### Multi-select

- Replace `selected: String` with `selectedIds: List<String>` plus a `selectionMode`
  boolean.
- Single tap selects one item as today.
- Long press enters selection mode and toggles that item.
- Selection mode shows a count and exposes Copy, Move, Delete, Share, Archive,
  Select all, and Cancel.
- Existing one-shot in-app clipboard still applies: Copy consumes on successful
  paste/move.
- All destructive bulk actions use the current confirmation pattern.

### Archive dependencies

Add jars:

- `zip4j-2.11.6.jar` — Apache-2.0, ~210 KB. Creates/extracts ZIP, AES, Zip64,
  split ZIP, progress monitor.
- `commons-compress-1.28.0.jar` — Apache-2.0, ~1.1 MB. TAR/GZ/BZ2/XZ/7z read and
  ZIP extras.
- `commons-io-2.20.0.jar`, `commons-codec-1.19.0.jar`,
  `commons-lang3-3.18.0.jar` — Commons Compress compile dependencies.
- `xz-1.10.jar` — 0BSD, needed for XZ/LZMA support.
- `junrar-7.5.5.jar` — RAR read/extract only, ~162 KB.

No native libraries. No `.so`. Build remains 16KB-page safe.

### Archive operations

Add:

- `ArchiveFormatDetector` — extension + magic-byte sniffing.
- `ArchiveBrowser` — list entries as DataItems through ArchiveDataStore.
- `ArchiveExtractor` — extract all or selected entries to a destination.
- `ArchiveCreator` — create ZIP/TAR/TGZ from selected DataItems.
- `ArchivePasswordPrompt` — password entry for encrypted ZIP/RAR.
- `ArchiveProgress` — worker-thread progress/cancel adapter.

Supported operations:

| Format | Browse | Extract | Create |
|---|---|---|---|
| ZIP | yes | yes | yes |
| ZIP AES/password | yes | yes | yes |
| split ZIP | detect/report | yes | no |
| TAR | yes | yes | yes |
| TGZ / TAR.GZ | yes | yes | yes |
| GZ single file | limited | yes | no |
| BZ2 single file | limited | yes | no |
| XZ / TAR.XZ | yes | yes | no |
| RAR / RAR5 | yes | yes | no |
| 7z | no | no | no |

### Archive security

- Reject absolute entry paths, `..`, backslash traversal, and non-canonical
  destinations.
- Skip or reject symlink entries; do not let archives create links.
- Enforce max entries `10000`, max uncompressed bytes `2 GiB` per operation, and
  max compression ratio `200:1`.
- Extract to a temp directory, then move completed items into the destination.
- Reuse conflict choices: Rename / Replace / Skip / Cancel.
- Never auto-open extracted files.
- Log named archive events only; no file contents.

### Logging and settings

- Add events: `sd/grant`, `sd/revoke`, `select/mode`, `archive/open`,
  `archive/extract`, `archive/create`, `archive/error`.
- Settings adds "Removable SD card" status and Re-grant/Clear action.
- Archive operations use existing progress dialog patterns.

## Files to add or modify

- `FilesPage.java` — DataItem IDs, SAF rail item, multi-select, archive actions.
- Add `DataItem.java`, `DataStore.java`, `LocalDataStore.java`, `SafDataStore.java`.
- Add `ArchiveDataStore.java`, `ArchiveFormatDetector.java`, `ArchiveBrowser.java`,
  `ArchiveExtractor.java`, `ArchiveCreator.java`, `ArchivePasswordPrompt.java`.
- Modify `AndroidManifest.xml` for provider/activity only if SAF intent handling
  requires it.
- Modify `scripts/build-apk-nogradle.sh` to include `libs/*.jar` in javac/D8.
- Add `libs/LICENSES.md` and jar files.
- Update docs, audits, tests, release artifacts.

## Verification

- JVM tests for DataItem key handling and archive path safety using pure-Java
  path normalization helpers.
- Audit checks for SAF action, persisted permission, jar declarations, archive
  labels, multi-select strings, no native libs, and no 7z-Junior code.
- Manual checklist covers:
  - grant SD card, browse, copy in/out, delete warning;
  - multi-select copy/move/delete/share;
  - ZIP browse/create/extract, AES prompt if available;
  - TAR/TGZ/XZ/RAR extract;
  - traversal/zip-bomb rejection behavior.

## Decisions made here

- v1.4 covers Phase A + chosen Phase B scope together.
- SAF tree is authoritative for removable SD; raw `/storage/*` scan is removed.
- Multi-select is required before archive creation.
- Archive creation: ZIP, TAR, TGZ only.
- Archive read/extract: ZIP, TAR family, XZ, RAR.
- 7z, document viewers, WebView, and search remain later revisions.
- Pure Java jars only; no native archive engine in v1.4.

## Risks

- SAF is slower than raw File on some devices; acceptable for correctness.
- Users may need to re-grant SD access after factory reset or app data clear.
- Commons Compress brings several transitive jars; license notices must ship.
- RAR support is extraction-only due to junrar restrictions.
- Large archives need progress and cancellation to avoid ANRs.
