# Aetherix-Explorer v1.1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add reversible Trash deletion, hidden-file viewing, Android-default file opening, and versioned source/APK preservation to Sojourner v1.1.

**Architecture:** Local-only Android app with a single `FilesPage`, a pure-Java trash index codec, a minimal framework `ContentProvider` for `ACTION_VIEW`, and a no-Gradle build that emits version-paired APK/source artifacts. Trash is app-owned under `/sdcard/Android/.Trash/com.aetherix.explorer/` with `index.tsv`.

**Tech Stack:** Android SDK 35, minSdk 26, Java 7-style source, framework-only dependencies, org-free pure Java metadata codec, aapt2/javac/D8/zipalign/apksigner, shell audit + JVM tests.

**Spec:** `/root/Aetherix-Explorer/docs/superpowers/specs/2026-12-01-aetherix-explorer-v1.1-design.md`

## Global Constraints

- Project root: `/root/Aetherix-Explorer`; package: `com.aetherix.explorer`.
- User-visible title: `Sojourner`; project directory and package do not change.
- Version: `1.1.0`, `versionCode=2`.
- No lambda expressions and no diamond operators in Java sources.
- No AndroidX or third-party runtime libraries.
- `minSdkVersion=26`, `targetSdkVersion=35`, All-files access gate retained.
- Trash root: `/sdcard/Android/.Trash/com.aetherix.explorer/`.
- Trash index: `index.tsv`, pure Java, JVM-testable.
- Oversize/cross-volume threshold: 100 MiB or different `File.getStore()` identity.
- Hidden toggle persists in `sojourner_prefs`; hidden filtering is display-only.
- Viewer authority: `com.aetherix.explorer.files`; read-only `content://` Uris only.
- Every version publishes `<tag>-source.tar.gz` beside `<tag>.apk` in the same release directory; earlier release directories are immutable.
- Do not commit; no git repo is expected.

## Review Focus

- Corrupt or unwritable trash index must block all trash operations, not silently lose items; pinned by Task 2 `TrashIndexTest` and Task 3 `trash` audit.
- Oversized or cross-volume deletes must warn before permanent deletion; pinned by Task 3 `trash` audit and manual checklist.
- Hidden files must not be dropped by copy operations when the toggle is off; pinned by Task 4 `view` audit and manual checklist.
- Content provider must reject path traversal and serve only allowed roots; pinned by Task 4 `ProviderPathTest`.
- A new build must publish its exact source snapshot with its APK and leave previous release directories untouched; pinned by Task 1 `v11` audit and Task 5 final checks.

---

### Task 1: Version, rename, and release snapshot gate

**Files:**
- Modify: `/root/Aetherix-Explorer/next-version.properties`
- Modify: `/root/Aetherix-Explorer/android/app/src/main/AndroidManifest.xml`
- Modify: `/root/Aetherix-Explorer/android/app/src/main/res/values/strings.xml`
- Modify: `/root/Aetherix-Explorer/README.md`
- Modify: `/root/Aetherix-Explorer/docs/MANUAL_TEST_CHECKLIST.md`
- Modify: `/root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
- Modify: `/root/Aetherix-Explorer/tests/audit-port.sh`

**Interfaces:**
- Consumes: v1 build/release layout.
- Produces:
  - `bash tests/audit-port.sh v11` passes only when v1.1 version/rename/source rules are present.
  - Build publishes `Aetherix-Explorer-v1.1.0+2.apk` and `Aetherix-Explorer-v1.1.0+2-source.tar.gz` in `/sdcard/Download/Aetherix-Explorer/releases/v1.1.0+2/`.

- [ ] **Step 1: Record v1 release checksums**

Run: `(cd /sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1 && sha256sum * > /root/Aetherix-Explorer/.superpowers/sdd/2026-12-01-aetherix-explorer-v1/progress-v1-release.sha256)`
Expected: file created with APK, source, `INSTALL.txt`, and `SHA256SUMS` entries.

- [ ] **Step 2: Add and run the failing v11 audit mode**

Add mode `v11` to `tests/audit-port.sh`. It must assert:
  - `next-version.properties` contains `versionCode=2` and `versionName=1.1.0`;
  - manifest contains `android:versionCode="2"` and `android:versionName="1.1.0"`;
  - `strings.xml` contains `Sojourner` and does not contain `Wayfarer`;
  - README and manual checklist contain `Sojourner` and do not contain `Wayfarer`;
  - build script excludes `*.keystore` from the source archive;
  - build script contains `Aetherix-Explorer-v1.1.0+2-source.tar.gz`;
  - release directory check for v1.1 APK/source;
  - no `Wayfarer` in build script install text.

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh v11`
Expected: FAIL because version is still `1.0.0`.

- [ ] **Step 3: Implement version/rename/source-gate changes**

Set `versionCode=2`, `versionName=1.1.0`, and matching manifest values. Replace user-visible `Wayfarer` with `Sojourner` in strings, README, checklist, and build-script install text. Update audit assertions that still expect `Wayfarer`. Add `--exclude='*.keystore'` to the `tar` command. Keep `Aetherix-Explorer` as APK and project basename.

- [ ] **Step 4: Verify v11 audit and build**

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh v11 && bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: `OK: v11`; build publishes v1.1.0+2 APK/source with no overwrite flag.

- [ ] **Step 5: Verify v1 release is unchanged**

Run: `(cd /sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1 && sha256sum -c /root/Aetherix-Explorer/.superpowers/sdd/2026-12-01-aetherix-explorer-v1/progress-v1-release.sha256)`
Expected: all v1 artifacts OK.

### Task 2: Pure-Java trash index and directory sizing

**Files:**
- Create: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/TrashIndex.java`
- Modify: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/FileOps.java`
- Create: `/root/Aetherix-Explorer/tests/TrashIndexTest.java`
- Modify: `/root/Aetherix-Explorer/tests/FileOpsTest.java`
- Modify: `/root/Aetherix-Explorer/tests/audit-port.sh`

**Interfaces:**
- Consumes: nothing from v1 beyond `FileOps`.
- Produces:
  - `TrashRecord` with `id`, `name`, `type`, `originalPath`, `trashedAt`, `size`, `storageId`.
  - `TrashIndex.read(File file) -> List<TrashRecord>`.
  - `TrashIndex.write(File file, List<TrashRecord> records) -> void`.
  - `FileOps.directorySize(File directory) -> long`.
  - `FileOps.isAllowedContentPath(String path) -> boolean`.

- [ ] **Step 1: Write failing JVM tests**

Create `tests/TrashIndexTest.java` asserting:
  - two records round-trip through `TrashIndex.write` then `TrashIndex.read` with all fields equal;
  - corrupt `index.tsv` causes `TrashIndex.read` to throw `IOException`;
  - a record path containing tabs and Unicode round-trips.

Extend `tests/FileOpsTest.java` asserting:
  - `directorySize` returns the sum of file lengths in nested directories;
  - `directorySize` skips a symlink to a directory;
  - `isAllowedContentPath` accepts `/sdcard/Download/a.txt` and rejects `/data/data/app/a.txt`.

- [ ] **Step 2: Run tests to verify they fail**

Run:
`javac -d /tmp/opencode/trash-test android/app/src/main/java/com/aetherix/explorer/FileOps.java tests/FileOpsTest.java tests/TrashIndexTest.java && java -cp /tmp/opencode/trash-test TrashIndexTest && java -cp /tmp/opencode/trash-test FileOpsTest`
Expected: FAIL because `TrashIndex.java` and new `FileOps` methods do not exist.

- [ ] **Step 3: Implement TrashIndex and FileOps additions**

Implement `TrashIndex` in pure Java with Base64-escaped fields and tab delimiters. Implement `TrashRecord` as a public static nested class. Implement `FileOps.directorySize(File)` with symlink skip and unreadable-child tolerance. Implement `FileOps.isAllowedContentPath(String)` for shared storage, `/storage/*`, and the app trash root.

- [ ] **Step 4: Run JVM tests**

Run the same compile/test command from Step 2.
Expected: `TrashIndexTest OK` and `FileOpsTest OK`.

- [ ] **Step 5: Add and verify trash audit mode**

Add mode `trash` to `audit-port.sh` checking the new classes/methods and the absence of `JSONObject`/`JSONArray` in `TrashIndex.java`. Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh trash`
Expected: `OK: trash`.

### Task 3: Trash operations in FilesPage

**Files:**
- Modify: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/FilesPage.java`
- Modify: `/root/Aetherix-Explorer/tests/audit-port.sh`

**Interfaces:**
- Consumes: `TrashIndex`, `FileOps.directorySize`.
- Produces:
  - `trashRoot() -> String`
  - `moveToTrash(String path, boolean directory) -> void`
  - `restoreSelected() -> void`
  - `deleteForeverSelected() -> void`
  - `emptyTrash() -> void`
  - `loadTrashRecords() -> List<TrashRecord>`

- [ ] **Step 1: Add and run failing trash UI audit**

Add checks to `trash` mode for:
  - `trashRoot()`, `moveToTrash(`, `restoreSelected(`, `deleteForeverSelected(`, `emptyTrash(`;
  - exact strings `Delete forever?`, `Empty Trash?`, `Restore`, `Empty Trash`;
  - `index.tsv`, `TRASH_LIMIT = 100 * 1024 * 1024`;
  - `TrashIndex.read(` and `TrashIndex.write(`.

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh trash`
Expected: FAIL because FilesPage lacks trash operations.

- [ ] **Step 2: Implement trash storage and listing**

Point Recycle Bin at `trashRoot()`. In `listEntries`, when `current.type` is `trash`, load records from `TrashIndex` and return display entries using record names with original path in metadata. Exclude `index.tsv` from display.

- [ ] **Step 3: Implement delete-to-Trash and action rows**

Replace ordinary deletion with `moveToTrash`: protected paths still reject; oversized/cross-volume paths show a permanent-delete warning; normal paths write index first, move item, then roll back index on failure. In Trash, change action rows to `Restore / Delete forever / Empty Trash` plus `Details`; outside Trash retain existing actions.

- [ ] **Step 4: Implement restore, delete forever, and empty Trash confirmation**

`restoreSelected()` recreates parent folders, handles conflicts with the existing Rename/Replace/Skip/Cancel flow, then removes the index record. `deleteForeverSelected()` and `emptyTrash()` show non-dismissable confirmations; `emptyTrash()` reports item count and `directorySize` total. All Trash operations stop with an error if the index is corrupt.

- [ ] **Step 5: Verify trash audit and build**

Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh trash && OVERWRITE_RELEASE=1 bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: `OK: trash`; build succeeds.

### Task 4: Hidden toggle and Android-default viewing

**Files:**
- Add: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/SojournerFileProvider.java`
- Modify: `/root/Aetherix-Explorer/android/app/src/main/AndroidManifest.xml`
- Modify: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/FilesPage.java`
- Modify: `/root/Aetherix-Explorer/tests/audit-port.sh`

**Interfaces:**
- Consumes: `FileOps.isAllowedContentPath`.
- Produces:
  - `listEntries(Location, String, boolean includeHidden) -> List<Entry>`.
  - `SojournerFileProvider` with authority `com.aetherix.explorer.files`.
  - `viewSelected() -> void`.

- [ ] **Step 1: Add and run failing view audit**

Add mode `view` to `audit-port.sh` checking:
  - provider class file exists and manifest declares `com.aetherix.explorer.files`;
  - `FilesPage.java` contains `Intent.ACTION_VIEW`, `FLAG_GRANT_READ_URI_PERMISSION`, `MimeTypeMap`, `showHidden`, `sojourner_prefs`, and `listEntries(Location location, String directoryPath, boolean includeHidden)`;
  - `copyTree` calls `listEntries(source, fromDir, true)`.

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh view`
Expected: FAIL because viewer/hidden toggle do not exist.

- [ ] **Step 2: Implement hidden toggle**

Add persisted `showHidden` loaded from `sojourner_prefs`. Add a `Hidden: off/on` button in the path row. Change `listEntries` to accept `includeHidden`; display passes `showHidden`; copy passes `true`; Trash metadata remains hidden.

- [ ] **Step 3: Implement SojournerFileProvider**

Create a read-only framework `ContentProvider` with authority `com.aetherix.explorer.files`, `openFile` using `ParcelFileDescriptor.MODE_READ_ONLY`, `getType` from `MimeTypeMap`, `query` for `OpenableColumns`, and path validation through `FileOps.isAllowedContentPath`. Add manifest provider with `exported=true` and `grantUriPermissions=true`.

- [ ] **Step 4: Implement viewSelected behavior**

For a selected file, `openSelected()` calls `viewSelected()`. Build `ACTION_VIEW` with content Uri, MIME type, and read Uri permission; if `resolveActivity` is null, toast `No app can open this file`. Never use `file://`.

- [ ] **Step 5: Verify view audit and build**

Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh view && OVERWRITE_RELEASE=1 bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh`
Expected: `OK: view`; build succeeds.

### Task 5: Deferred minors, final audit, and immutable release pair

**Files:**
- Modify: `/root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/FilesPage.java`
- Modify: `/root/Aetherix-Explorer/tests/audit-port.sh`
- Modify: `/root/Aetherix-Explorer/docs/MANUAL_TEST_CHECKLIST.md`
- Modify: `/root/Aetherix-Explorer/README.md`

**Interfaces:**
- Consumes: all earlier tasks.
- Produces: final v1.1 APK/source release pair and passing final audit.

- [ ] **Step 1: Add and run failing minors audit**

Add mode `minors` to `audit-port.sh` and make `final` compose
`scaffold ui files shell java v11 trash view minors`. The `minors` mode checks:
  - `selectedType = null` in `back()` and `forward()`;
  - `exists(current, selected)` in `copySelected()`;
  - cumulative copy counters such as `copyBytes`, `copyTotal`, `copyFiles`;
  - `absent_re(` exists and `absent()` uses fixed-string matching.

Run: `bash /root/Aetherix-Explorer/tests/audit-port.sh minors`
Expected: FAIL because minors are still open.

- [ ] **Step 2: Fix deferred minors**

Clear `selectedType` with `selected` on Back/Forward. Verify clipboard source exists before Copy. Track cumulative copied bytes and file counts during folder copy. Split audit helpers into fixed-string `absent()` and regex `absent_re()`.

- [ ] **Step 3: Update release docs**

README and checklist must describe Sojourner, Trash/restore/empty, hidden toggle, viewer behavior, and build/source snapshot policy.

- [ ] **Step 4: Run final suite**

Run:
`bash /root/Aetherix-Explorer/tests/audit-port.sh final && javac -d /tmp/opencode/trash-test /root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/FileOps.java /root/Aetherix-Explorer/android/app/src/main/java/com/aetherix/explorer/TrashIndex.java /root/Aetherix-Explorer/tests/FileOpsTest.java /root/Aetherix-Explorer/tests/TrashIndexTest.java && java -cp /tmp/opencode/trash-test FileOpsTest && java -cp /tmp/opencode/trash-test TrashIndexTest`
Expected: all audits and JVM tests pass.

- [ ] **Step 5: Build and verify versioned artifacts**

Run:
`bash /root/Aetherix-Explorer/scripts/build-apk-nogradle.sh && /opt/android-sdk/build-tools/36.0.0/aapt2 dump badging /root/Aetherix-Explorer/build/nogradle/Aetherix-Explorer-v1.1.0+2.apk | rg 'package:' && (cd /sdcard/Download/Aetherix-Explorer/releases/v1.1.0+2 && sha256sum -c SHA256SUMS) && (cd /sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1 && sha256sum -c /root/Aetherix-Explorer/.superpowers/sdd/2026-12-01-aetherix-explorer-v1/progress-v1-release.sha256)`
Expected: v1.1 badging shows code 2/name 1.1.0; both v1.1 and v1 checksums pass; v1 release unchanged.
