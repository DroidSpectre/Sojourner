# Aetherix-Explorer v1 design

Date: 2026-12-01

## Intent

Build a standalone, local-only Android file explorer by porting the proven
`FilesPage` UI from LatchKey into a new app. The user chose the fastest route:
direct port, not a clean-room rewrite and not a shared library extraction.

Project: `Aetherix-Explorer`
Package: `com.aetherix.explorer`
App title: **Wayfarer** (chosen here as a synonym for wanderer/explorer)

## Why

LatchKey's file explorer is already stable on-device: it has a full-height
single-pane layout, local locations, breadcrumbs with listability checks,
selection, folder copy/delete, confirmations, and working transfers. Removing
LAN/BT and the server turns it into a focused file manager without re-solving
the UI and file-operation bugs.

## Goals

- Local-only v1: this device and its shared/removable storage.
- Reuse the existing explorer behavior and visual design as the baseline.
- No Bluetooth, LAN, TLS, pairing, HTTP server, agent bootstrap, or notifications.
- Java sources with no lambda expressions and no diamond operators.
- All-files access with a clear grant flow.
- Buildable without Gradle, reusing the toolchain approach from LatchKey.
- Publish an installable APK with source/hash artifacts in a release directory.

## Non-goals

- Remote peers, cloud storage, or cross-device transfer.
- Root access or access to other apps' private data (`/data/data/<app>`).
- Media playback/editing, archive extraction, text editing, or search.
- Undo/Trash semantics beyond browsing the device's existing `.Trash` location.
- Public signing/release infrastructure; v1 uses a dedicated debug keystore.
- Google Play submission and policy review.

## Constraints

- Android `minSdkVersion=26`, `targetSdkVersion=35`, same as LatchKey.
- `MANAGE_EXTERNAL_STORAGE` is special on API 30+: it cannot be granted by a
  runtime dialog, so the app must open system All-files access settings and
  check `Environment.isExternalStorageManager()`.
- Because `minSdkVersion=26` is retained, API 26–29 cannot use those APIs. Those
  versions must request `READ_EXTERNAL_STORAGE` and `WRITE_EXTERNAL_STORAGE` at
  runtime and treat `WRITE_EXTERNAL_STORAGE` as the access check.
- For compatibility include `READ_EXTERNAL_STORAGE` with `maxSdkVersion=32`,
  `WRITE_EXTERNAL_STORAGE` with `maxSdkVersion=29`, and
  `android:requestLegacyExternalStorage="true"`.
- Google Play restricts All-files access; public distribution needs a
  file-manager justification and a release signing key. This is a later gate,
  not a v1 build requirement.
- Framework-only UI; no AndroidX or third-party runtime libraries.
- Keep Java 7-style syntax throughout: explicit generic type arguments and
  anonymous inner classes. Compile with `javac -source 8 -target 8` for toolchain
  compatibility even though the source avoids Java 8 syntax.

## Approaches considered

1. **Direct port (chosen).** Copy `FilesPage.java`, the used subset of `Ui.java`,
   and the needed drawables; strip remote/proxy code; add a minimal host Activity,
   manifest, resources, and build script. Fastest and preserves verified behavior.
2. **Clean-room rewrite.** Keep only the interaction rules and rebuild smaller.
   More room to polish, but higher risk and slower.
3. **Shared library extraction.** Make one browser core for LatchKey and this app.
   Best long-term, but couples two projects and slows v1.

The user chose approach 1.

## Design

### Project layout

Create `/root/Aetherix-Explorer` with:

```text
android/app/src/main/AndroidManifest.xml
android/app/src/main/java/com/aetherix/explorer/MainActivity.java
android/app/src/main/java/com/aetherix/explorer/FilesPage.java
android/app/src/main/java/com/aetherix/explorer/Ui.java
android/app/src/main/res/drawable/ic_folder.xml
android/app/src/main/res/drawable/ic_home.xml
android/app/src/main/res/drawable/ic_camera.xml
android/app/src/main/res/drawable/ic_launcher_foreground.xml
android/app/src/main/res/values/strings.xml
android/app/src/main/res/values/themes.xml
android/app/src/main/res/values/colors.xml
scripts/build-apk-nogradle.sh
next-version.properties
README.md
```

Launcher icons can start from a new simple compass/wanderer vector foreground;
if no new icon is produced before the first build, a clearly marked placeholder
is acceptable for v1.

### MainActivity

A thin host Activity:

- Creates a root `FrameLayout`.
- Uses `hasAllFilesAccess()`: on API 30+ it returns
  `Environment.isExternalStorageManager()`; on API 26–29 it returns whether
  `WRITE_EXTERNAL_STORAGE` is granted.
- If access is missing, shows a small grant panel: app name, one-line
  explanation, and a **Grant all files access** button.
- The button uses `openAllFilesSettings()`: on API 30+ it opens
  `Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` with
  `Uri.parse("package:com.aetherix.explorer")`, falling back to
  `Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`; on API 26–29 it calls
  `requestPermissions(...)` for `READ_EXTERNAL_STORAGE` and
  `WRITE_EXTERNAL_STORAGE`.
- On `onResume` and `onRequestPermissionsResult`, rechecks access; once granted,
  replaces the panel with `FilesPage.build(this)`.
- Applies system-window insets as padding to the root, matching LatchKey's
  `applyInsets`.
- Uses no lambda expressions and no diamond operators.

### FilesPage port

Port the current LatchKey `FilesPage.java` and make these edits:

- Change package to `com.aetherix.explorer`.
- Remove imports/uses of `Base64`, `JSONObject`, `JSONArray`, `UUID`,
  `LanProxy`, `BtProxy`, and any `Json` helper.
- Remove paired LAN/BT device discovery from `loadLocations()`.
- Keep local locations:
  - `SDCARD` from readable `/storage/*` entries excluding `emulated` and `self`.
  - `MainStorage` at `/`.
  - `Downloads` at `Environment.getExternalStorageDirectory()/Download`.
  - `Images` at `.../DCIM`.
  - `Recycle Bin` from the existing `.Trash` candidate probe, starting with
    `/sdcard/Android/.Trash`.
- Simplify `Location` to local-only fields. Keep `key()`, `defaultPath`, `path`,
  `label`, and `icon`; the type string can remain for stable history keys.
- Replace every remote branch with its local `File` equivalent:
  - `listEntries`: `File.listFiles()` with the existing sort and error row.
  - `canOpen`: `isDirectory() && canRead() && listFiles() != null`.
  - `exists`: `File.exists()`.
  - `sizeOf`, `readChunk`, `writeChunk`: local `RandomAccessFile` chunking.
  - `ensureDirectory`, `copyTree`, `deleteSelected`: local `mkdirs`, recursive
    copy, recursive delete.
- Keep per-location history and forward stacks, Home/Back/Up/Forward/Refresh,
  clickable breadcrumbs, red disabled breadcrumbs for unlistable folders,
  single-tap selection, double-tap/`Open`, action rows, progress dialog,
  folder copy/delete, rename/replace/skip/cancel conflict handling, and
  non-dismissable delete confirmation.
- Keep `CHUNK = 256 * 1024` for progress reporting during local copies.

### Ui port

Port only the pieces `FilesPage` actually uses:

- Colors: `BG`, `CARD`, `CARD_DEEP`, `BORDER`, `TEXT`, `MUTED`, `FAINT`, `TEAL`, `RED`.
- Kind constants: `KIND_PRIMARY`, `KIND_SECONDARY`, `KIND_DANGER`, `KIND_MUTED`.
- Methods: `dp`, `text`, `card`, `sans`, `sansMedium`, `sansBold`, `mono`,
  `button`, `icon`, and `withAlpha` if needed by button backgrounds.
- Drop unrelated helpers such as pills, dividers, icon boxes, and gradients
  unless compilation requires them.

### Resources and manifest

- Copy only `ic_folder.xml`, `ic_home.xml`, `ic_camera.xml` from LatchKey.
- Use `android.R.drawable.ic_menu_delete` and `android.R.drawable.ic_menu_save`
  for the remaining icons, as the current page does.
- Manifest:
  - `package="com.aetherix.explorer"`
  - `versionCode=1`, `versionName="1.0.0"`
  - minSdk 26, targetSdk 35
  - `MANAGE_EXTERNAL_STORAGE`
  - `READ_EXTERNAL_STORAGE` maxSdk 32, `WRITE_EXTERNAL_STORAGE` maxSdk 29
  - `android:requestLegacyExternalStorage="true"`
  - one exported launcher Activity, `MainActivity`
  - app label `Wayfarer`, theme based on LatchKey's dark theme or a minimal
    equivalent.

### Build and release artifacts

Adapt LatchKey's no-Gradle build script:

- Remove discovery-site generation, `zxing`, `ServerRuntime.VERSION` checks,
  LatchKey package paths, and LatchKey publish text.
- Keep aapt2 compile/link, javac, D8, zipalign, apksigner, SHA-256 output,
  source archive, and release directory.
- Use a new keystore `aetherix-explorer.keystore` with its own alias/password.
- Publish to `/sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1/`.
- Keep `next-version.properties` as the single version source plus manifest
  validation.

### Verification

Build and manual install checklist:

1. Build succeeds; APK badging shows `com.aetherix.explorer` version 1.0.0.
2. Fresh install shows the grant panel. On API 30+ the All-files settings path
   grants access; on API 26–29 the runtime storage request grants access. In
   both cases the explorer appears only after the check succeeds.
3. Local locations render; removable SD appears only if present/readable.
4. Breadcrumbs/back/forward/home/up/refresh work; unlistable crumbs are red and
   disabled.
5. Single tap selects folders; `Open`/double-tap navigates.
6. Copy a file between two local folders; verify progress and bytes.
7. Copy a folder recursively; verify nested files.
8. Conflict dialog offers Rename/Replace/Skip/Cancel; each behaves as named.
9. Delete file and delete folder both show confirmation; folder delete is recursive.
10. No UI collapse: list fills available height and scrolls.

## Decisions made here

- App title is **Wayfarer**; it can be changed later without affecting code structure.
- Keep `minSdkVersion=26` and port LatchKey's SDK-guarded permission fallback.
  Raising minSdk to 30 was considered and rejected.
- Build system is the adapted no-Gradle script, not Gradle.
- v1 uses a dedicated debug keystore; a release key is a public-launch task.
- No shared library extraction and no refactor of LatchKey itself.
- No launcher-image generation is required for v1; a simple vector/placeholder is enough.

## Risks

- All-files access is special and Play-restricted; local sideload is the v1 path.
- OEM storage layouts can vary; the explorer must tolerate `listFiles() == null`.
- Recursive copy/delete needs careful path handling to avoid copying a folder into itself.
- No undo: confirmations are the only guard for destructive actions.
- The current page has no search, sorting controls, or file preview; that is
  intentional for v1.

## Handoff

A builder should be able to create the full project from this document without
asking about architecture. Remaining choices are cosmetic or local to files
(icon art, exact theme values, README wording, keystore password) and are the
builder's call.
