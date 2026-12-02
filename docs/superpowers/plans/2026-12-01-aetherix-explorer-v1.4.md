# Aetherix-Explorer v1.4 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add SAF removable SD access, multi-select, and pure-Java archive browse/create/extract for ZIP, TAR/GZ/XZ, and RAR read.

**Architecture:** Introduce a DataItem/DataStore layer so local files, SAF documents, and archive entries share one selection/operation model. FilesPage consumes this layer, while archive backends use zip4j, Apache Commons Compress, and junrar. No native libraries and no AndroidX.

**Tech Stack:** Android framework, Java 7-style source, aapt2/javac/D8, pure-Java jars: zip4j 2.11.6, Commons Compress 1.28.0, Commons IO 2.20.0, Commons Codec 1.19.0, Commons Lang3 3.18.0, XZ 1.10, junrar 7.5.5.

**Spec:** `/root/Aetherix-Explorer/docs/superpowers/specs/2026-12-01-aetherix-explorer-v1.4-design.md`

## Global Constraints

- Version `1.4.0`, `versionCode=7`.
- Package `com.aetherix.explorer`; title `Sojourner`.
- No lambda expressions, no diamond operators, no AndroidX, no native `.so` files.
- minSdk 26, targetSdk 35.
- Archive scope: ZIP create/extract/view; TAR/TGZ create; TAR/GZ/BZ2/XZ extract; RAR read/extract.
- No 7z support, no RAR creation, no built-in document viewers/WebView.
- SAF tree access is authoritative for removable SD; no raw `/storage/*` scan.
- Archives must reject traversal, symlink entries, and zip bombs.
- Release publishes APK + exact source snapshot + `INSTALL.txt` + `SHA256SUMS`.
- Source archive excludes `build/`, `.superpowers/`, `.git/`, `*.apk`, `*.keystore`; includes `libs/*.jar` and `libs/LICENSES.md`.
- No subagents and no commit unless explicitly requested.

## Review Focus

- SAF grant must use `ACTION_OPEN_DOCUMENT_TREE` with persisted permission; pinned by Task 4 audit.
- Long-press selection must drive bulk actions without breaking one-shot clipboard; pinned by Task 5 audit.
- Archive entries must not traverse outside the destination or bypass size/ratio limits; pinned by Task 2 `ArchivePathsTest` and Task 6 `ArchiveSmokeTest`.
- Local/SAF/archive IDs must route to the correct DataStore; pinned by Task 2 `DataStoreRegistryTest`.
- Release jars, licenses, and no-native constraint must hold; pinned by Task 1 audit and Task 8 final verification.

---

### Task 1: Version gate, jars, and build integration

**Files:**
- Modify: `next-version.properties`, `AndroidManifest.xml`, `scripts/build-apk-nogradle.sh`, `tests/audit-port.sh`
- Create: `libs/LICENSES.md`

**Interfaces:**
- Consumes: v1.2.3 release layout.
- Produces: version 7/1.4.0, `v14` audit mode, jars available to javac/D8.

- [ ] **Step 1: Record v1.2.3 release checksums**

Run: `(cd /sdcard/Download/Aetherix-Explorer/releases/v1.2.3+6 && sha256sum * > /root/Aetherix-Explorer/.superpowers/sdd/2026-12-01-aetherix-explorer-v1.4/progress-v1.2.3-release.sha256)`
Expected: file created.

- [ ] **Step 2: Write failing v14 audit**

Add mode `v14` requiring version 7/1.4.0, all seven jar filenames, `libs/LICENSES.md`, `ACTION_OPEN_DOCUMENT_TREE`, `DataItem`, `DataStore`, `SafDataStore`, `multi`, `ArchiveHandle`, `ArchiveCreator`, `junrar`, and no `.so` in source tree.

Run: `bash tests/audit-port.sh v14`
Expected: FAIL.

- [ ] **Step 3: Bump version and update audit version checks**

Set version 7/1.4.0 in properties and manifest. Update scaffold/v14/final version checks and current release path to `v1.4.0+7`.

- [ ] **Step 4: Download jars and write license notices**

Create `libs/` and download exact jars from Maven Central:
  - `net/lingala/zip4j/zip4j/2.11.6/zip4j-2.11.6.jar`
  - `org/apache/commons/commons-compress/1.28.0/commons-compress-1.28.0.jar`
  - `commons-io/commons-io/2.20.0/commons-io-2.20.0.jar`
  - `commons-codec/commons-codec/1.19.0/commons-codec-1.19.0.jar`
  - `org/apache/commons/commons-lang3/3.18.0/commons-lang3-3.18.0.jar`
  - `org/tukaani/xz/1.10/xz-1.10.jar`
  - `com/github/junrar/junrar/7.5.5/junrar-7.5.5.jar`

Write `libs/LICENSES.md` with artifact, version, URL, and license for each jar. Note junrar is extraction-only.

- [ ] **Step 5: Wire jars into build**

Change build script to define `LIBS` from `libs/*.jar`, add it to javac `-cp`, and pass those jars to D8. Keep `zipalign` and apksigner flow unchanged.

- [ ] **Step 6: Verify audit and baseline build**

Run: `bash tests/audit-port.sh v14 && bash scripts/build-apk-nogradle.sh`
Expected: audit fails only on unimplemented symbols; build succeeds with jars dexed.

### Task 2: Data model and pure path/format helpers

**Files:**
- Create: `DataItem.java`, `DataStore.java`, `DataRegistry.java`, `ArchivePaths.java`, `ArchiveFormatDetector.java`
- Create tests: `tests/DataItemTest.java`, `tests/DataStoreRegistryTest.java`, `tests/ArchivePathsTest.java`, `tests/ArchiveFormatDetectorTest.java`

**Interfaces:**
- Consumes: nothing.
- Produces:
  - `DataItem(String id, String name, String type, long size, long mtime, String backend, String meta)`.
  - `DataStore.list(String parentId)`, `open(String id)`, `create(String parentId, String name, boolean truncate)`, `mkdir(String parentId, String name)`, `delete(String id)`, `exists(String id)`, `displayPath(String id)`.
  - `DataRegistry.backendFor(String id)` returning `local`, `saf`, or `archive`.
  - `ArchivePaths.safeRelative(String entryName)` and `safeDestination(String base, String entryName)`.
  - `ArchiveFormatDetector.detect(String name, byte[] head)` returning `zip`, `rar`, `tar`, `gz`, `bz2`, `xz`, or `unknown`.

- [ ] **Step 1: Write failing JVM tests**

Assert:
  - local id `/sdcard/a.txt` → `local`, `saf:...` → `saf`, `archive:...!x` → `archive`;
  - `ArchivePaths.safeRelative("../evil")` throws; `a/../b.txt` becomes `b.txt`; backslashes normalized;
  - `safeDestination("/tmp/out", "/abs/evil")` throws;
  - magic bytes detect ZIP `PK`, RAR `Rar!`, GZ `1f 8b`, BZ2 `BZh`, XZ `fd 37 7a`, and unknown.

- [ ] **Step 2: Run tests to verify failure**

Run the javac/java command for these four tests.
Expected: FAIL because classes do not exist.

- [ ] **Step 3: Implement classes**

Use pure Java only. No Android imports. No lambdas or diamonds.

- [ ] **Step 4: Run tests**

Expected: all four print OK.

### Task 3: LocalDataStore and FilesPage data migration

**Files:**
- Create: `LocalDataStore.java`
- Modify: `FilesPage.java`

**Interfaces:**
- Consumes: `DataItem`, `DataStore`, `DataRegistry`.
- Produces: `LocalDataStore`, `toDataItems(List<Entry>)`, and FilesPage operations accepting DataItem IDs.

- [ ] **Step 1: Add audit checks**

Require `LocalDataStore`, `toDataItems(`, `DataRegistry.backendFor(`, and no direct `new RandomAccessFile(selected` in FilesPage.

Run: `bash tests/audit-port.sh v14`
Expected: FAIL.

- [ ] **Step 2: Implement LocalDataStore**

Implement DataStore using `java.io.File`, `FileInputStream`, `FileOutputStream`, and `RandomAccessFile` where needed. `mkdir` uses `mkdirs`.

- [ ] **Step 3: Migrate FilesPage**

Convert current `Entry` rows to `DataItem` at selection/list boundaries. Copy/paste/delete/details/view operations pass through `DataRegistry.backendFor(id)` and LocalDataStore for local IDs.

- [ ] **Step 4: Verify audit and build**

Run: `bash tests/audit-port.sh v14 && OVERWRITE_RELEASE=1 bash scripts/build-apk-nogradle.sh`
Expected: checks pass; build succeeds.

### Task 4: SAF removable SD

**Files:**
- Create: `SafTreeStore.java`, `SafDataStore.java`
- Modify: `FilesPage.java`, `AndroidManifest.xml` only if needed

**Interfaces:**
- Consumes: `DataStore`, `DataRegistry`.
- Produces:
  - `SafTreeStore.hasGrant(Context)`, `requestGrant(Activity, int)`, `clear(Context)`.
  - `SafDataStore(Context, String treeUriString)`.

- [ ] **Step 1: Add audit checks**

Require `ACTION_OPEN_DOCUMENT_TREE`, `FLAG_GRANT_PERSISTABLE_URI_PERMISSION`, `getPersistedUriPermissions`, `saf_tree_uri`, `SafDataStore`, and absence of `removableStorage()`.

Run: `bash tests/audit-port.sh v14`
Expected: FAIL.

- [ ] **Step 2: Implement SafTreeStore**

Open document tree, persist permission, store URI string, restore persisted permissions, clear URI and permission. Use request code `3108`.

- [ ] **Step 3: Implement SafDataStore**

Use `DocumentFile.fromTreeUri` and `DocumentsContract` for list/open/create/delete/mkdir/exists. IDs are `saf:` + document URI string. Name-based display only.

- [ ] **Step 4: Wire SDCard rail and settings**

Add rail item `SDCard`. If no grant, selecting it requests SAF. If granted, browse via SafDataStore. Add Settings row to re-grant/clear. SD deletes use permanent-delete warning because Trash is shared-storage-only.

- [ ] **Step 5: Verify audit and build**

Expected: audit OK for SAF checks; build succeeds.

### Task 5: Multi-select

**Files:** `FilesPage.java`

**Interfaces:**
- Consumes: `DataItem`, `DataStore`.
- Produces: `selectedIds`, `selectionMode`, bulk actions.

- [ ] **Step 1: Add audit checks**

Require `selectedIds`, `selectionMode`, `onLongItemClick` or equivalent, `Select all`, `Archive selected`, and `selectedIds.clear()`.

Run: `bash tests/audit-port.sh v14`
Expected: FAIL.

- [ ] **Step 2: Implement selection state**

Replace single `selected` with `List<String> selectedIds`. Single tap selects one; long press toggles selection mode and item. Update list/grid adapters to show selected state.

- [ ] **Step 3: Implement bulk actions**

Add bulk Copy, Move, Delete, Share, Archive, Select all, Cancel. Confirm destructive bulk actions. Keep clipboard one-shot after successful paste/move.

- [ ] **Step 4: Verify audit and build**

Expected: audit OK; build succeeds.

### Task 6: Archive engine

**Files:**
- Create: `ArchiveHandle.java`, `ArchiveEntryItem.java`, `ArchiveService.java`, `ZipArchive.java`, `TarArchive.java`, `RarArchive.java`, `ArchiveCreator.java`, `ArchivePasswordPrompt.java`, `ArchiveProgress.java`
- Test: `tests/ArchiveSmokeTest.java`

**Interfaces:**
- Consumes: `DataItem`, `DataStore`, `ArchivePaths`, `ArchiveFormatDetector`, jars.
- Produces:
  - `ArchiveService.open(DataItem archive) -> ArchiveHandle`.
  - `ArchiveHandle.list() -> List<ArchiveEntryItem>`, `open(String entryId)`, `extract(String entryId, DataStore target, String targetParent, ArchiveProgress progress)`.
  - `ArchiveCreator.create(List<DataItem> sources, String format, String outputName, String destinationId, ArchiveProgress progress)`.

- [ ] **Step 1: Write and run failing ArchiveSmokeTest**

Test creates and extracts a small ZIP and small TAR in a temp directory using the jars, asserting filenames and content. Run with all jars on javac/java classpath.
Expected: FAIL because archive classes do not exist.

- [ ] **Step 2: Implement ArchiveHandle/service and path safety**

Use ArchiveFormatDetector, enforce `ArchivePaths`, max entries `10000`, max uncompressed bytes `2 GiB`, ratio `200:1`, and reject symlink entries.

- [ ] **Step 3: Implement backends**

  - `ZipArchive`: zip4j browse/extract, AES/password prompt, split detection, ZIP create.
  - `TarArchive`: Commons Compress TAR/GZ/BZ2/XZ read and TAR/TGZ create.
  - `RarArchive`: junrar read/extract only; no create.

- [ ] **Step 4: Implement ArchiveCreator**

Create ZIP/TAR/TGZ from selected DataItems. Reject output inside source tree. Skip symlinks. Write temp file then atomic rename.

- [ ] **Step 5: Verify smoke test and build**

Run `ArchiveSmokeTest`, audit, and build. Expected: all pass.

### Task 7: Archive UI integration

**Files:** `FilesPage.java`

**Interfaces:**
- Consumes: `ArchiveService`, `ArchiveCreator`, multi-select.
- Produces: archive browsing, extract flow, create flow.

- [ ] **Step 1: Add audit checks**

Require `ArchiveService.open(`, `ArchiveCreator.create(`, `Extract archive`, `Create archive`, `archive/open`, `archive/extract`, `archive/create`.

Run: `bash tests/audit-port.sh v14`
Expected: FAIL.

- [ ] **Step 2: Browse archives**

Opening an archive DataItem uses ArchiveService.list() to display virtual folder entries. Back/breadcrumbs track archive root and nested folders.

- [ ] **Step 3: Extract flow**

Extract selected/archive-all entries to a chosen destination. Use conflict choices and progress dialog. Password prompt when needed.

- [ ] **Step 4: Create flow**

Multi-select → `Create archive` → choose ZIP/TAR/TGZ → name → destination → progress. Log only named events.

- [ ] **Step 5: Verify audit and build**

Expected: audit OK; build succeeds.

### Task 8: Documentation, final audit, and release pair

**Files:** README, CHANGELOG, VERSIONS, RELEASING, docs, audit

- [ ] **Step 1: Update documentation**

Document SAF SD, multi-select, archive formats, limits, licenses, and that 7z/document viewers remain later.

- [ ] **Step 2: Run full suite**

Run `audit final`, all JVM tests, and `ArchiveSmokeTest`. Expected: all pass.

- [ ] **Step 3: Build and verify**

Build v1.4.0+7, badging, checksums, v1.2.3 unchanged, no keystore/git/native libs in source archive, jars/licenses present.

- [ ] **Step 4: Handoff**

Report APK path, hashes, tests, and no commit/push/install.

## Self-review

- Spec coverage: SAF, multi-select, archive scope, security, jars, docs all mapped to tasks.
- Type consistency: `DataItem`/`DataStore`/`ArchiveHandle` names are used consistently.
- Step scan: each step has one verifiable result.
- Review Focus: each failure mode has a test or audit pin.
- Proportion: plan is longer than earlier plans because v1.4 introduces a storage abstraction and three archive backends; no code bodies are included.
