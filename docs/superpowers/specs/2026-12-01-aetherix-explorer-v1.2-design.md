# Aetherix-Explorer v1.2 design

Date: 2026-12-01

## Intent

Refine Sojourner's explorer UI and add settings, themes, in-app logs, thumbnail
viewing, a device-agnostic MainStorage root, one-shot in-app clipboard behavior,
and reversed/form-fitting breadcrumbs.

Version: `1.2.0`, `versionCode=3`.

## Goals

- Breadcrumb chips fit their text and are reversed: current folder anchored at
  the left, ancestors revealed by scrolling right.
- Settings is a rail item at the bottom of the location tree.
- Settings contains: theme selection, view mode, hidden-files toggle, permission
  list, clipboard viewer/clear, and activity log view/clear.
- Three themes: Teal (default/current), Purple, and Amber. Selection persists.
- MainStorage resolves through `Environment.getExternalStorageDirectory()` with
  no hardcoded `/storage/emulated/0/` string.
- In-app activity log records named user actions, app/system events, and errors.
  It does not record key presses, key contents, file contents, or credentials.
- Clipboard remains in-app only; a successful paste consumes the clipboard.
- File browser supports List and Grid/thumbnail modes, persisted like themes.

## Non-goals

- Device/Samsung clipboard access, enumeration, or deletion.
- Key logging, IME hooks, or raw input capture.
- Built-in viewers, archive extraction, editing, search/sort, move/cut,
  multi-select, remote/LAN/BT features, cloud, root, or other apps' private data.
- AndroidX/Glide/Coil or any third-party runtime library.

## Constraints

- Package remains `com.aetherix.explorer`; project directory remains
  `Aetherix-Explorer`.
- Java 7-style source: no lambdas and no diamond operators.
- minSdk 26, targetSdk 35, All-files/legacy storage permission flow retained.
- Framework-only UI and imaging APIs.
- All settings persist in SharedPreferences `sojourner_prefs`.
- Release artifacts remain version-paired APK + exact source snapshot; earlier
  release directories are immutable.

## Approaches considered

### MainStorage path

1. **Device-agnostic via `Environment.getExternalStorageDirectory()` (chosen).**
   Works across devices and avoids hardcoding `/storage/emulated/0/`.
2. **Hardcoded `/storage/emulated/0/`** — rejected by user.
3. **Enumerate `/storage/emulated/*`** — unnecessary and fragile.

### Clipboard

1. **In-app one-shot clipboard (chosen).** Copy sets one item; successful paste
   clears it; Settings shows current item and Clear.
2. **Mirror to Android clipboard** — rejected by user.
3. **Read/clear device clipboard history** — not possible through public APIs.

### Theme application

1. **Mutable accent palette in `Ui` + preference + activity recreate (chosen).**
   Small refactor, immediate full redraw, no dependency injection.
2. **Resource themes/styles** — more XML and style plumbing; limited dynamic
   switching without recreate anyway.
3. **Runtime view tint walk** — fragile as views are rebuilt often.

### View mode

1. **List + Grid with shared selection/actions and persisted mode (chosen).**
   Keeps behavior identical and avoids a new Activity.
2. **Separate Grid Activity** — duplicates navigation and clipboard state.
3. **Single custom RecyclerView-like view** — too much framework replacement.

### Thumbnails

1. **Framework-only thumbnail helper with cache (chosen).** Uses
   `BitmapFactory` with sampling, `ThumbnailUtils` for video, `PackageManager`
   for APK icons, generic icons otherwise.
2. **Third-party image library** — rejected by dependency constraint.
3. **No thumbnails, just larger list icons** — rejected by user request.

## Design

### Breadcrumbs

- `renderBreadcrumbs()` collects path components, then renders current folder
  first followed by ancestors toward the root.
- Each crumb uses `WRAP_CONTENT`, compact padding, 28dp height, and 10.5sp text.
- The `HorizontalScrollView` starts at scroll X 0, so the current folder is
  visible immediately; scrolling right reveals the path.
- Breadcrumb validation remains: unlistable folders are red and disabled.

### Settings rail item

- Add a `settings` Location-like rail item at the bottom with
  `R.drawable.ic_settings`.
- Selecting it replaces the explorer pane with a Settings pane; selecting any
  location returns to the explorer.
- Settings sections:
  - Appearance: theme radio/button row, view mode row.
  - Storage: MainStorage resolved path (read-only), hidden-files toggle.
  - Permissions: read-only status rows for All-files access (API 30+), legacy
    storage (API 26–29), and Uri grants (per-open, no persistent state), plus one
    actionable **Open system permissions** button that reuses the existing
    settings-intent flow.
  - Clipboard: current item name, source, type; Clear button.
  - Activity log: last N entries in a scrollable TextView; Clear button.
- Theme or view-mode changes persist and call `activity.recreate()` to rebuild
  the UI cleanly.

### State across recreate

- Add `ExplorerState`, a process-lifetime holder for `showSettings`,
  `currentLocationKey`, and `currentPath`. MainActivity restores the active pane
  from it; FilesPage restores the current folder from it after recreate.
- Add `ClipboardStore`, a process-lifetime holder for the single in-app
  clipboard item. Copy writes it; successful paste clears it; Settings reads and
  clears it. It survives theme/view-mode recreate and app backgrounding within
  the process, but not process death.
- Navigation history and forward stacks are intentionally not preserved across
  recreate.

### Themes

- `Ui` exposes `THEME_TEAL`, `THEME_PURPLE`, `THEME_AMBER`, `applyTheme(int)`,
  and a mutable `ACCENT` used wherever `TEAL` was the dominant color.
- Palettes:
  - Teal: accent `#2DD4BF`, deep `#0D9488`.
  - Purple: accent `#9B7CFF`, deep `#4C3584`.
  - Amber: accent `#FFB020`, deep `#A86B00`.
- Default is Teal. Selection stored as `theme`.

### MainStorage

- `mainStoragePath()` returns
  `Environment.getExternalStorageDirectory().getAbsolutePath()`.
- No hardcoded `/storage/emulated/0/` string in Java sources.
- The rail label remains `MainStorage`.

### Activity log

- Add `AppLog` using an app-private TSV file with timestamp, category, event,
  and sanitized message. Sanitization removes tabs/newlines and truncates.
- Cap at 1000 entries by trimming oldest lines.
- Log `app/start` once per process using a static guard in MainActivity; all
  other named events may repeat. Events: `permission/result`, `nav/*`,
  `clipboard/copy`, `clipboard/paste`, `clipboard/clear`, `copy/start`,
  `copy/done`, `copy/fail`, `trash/move`, `trash/restore`,
  `trash/delete_forever`, `trash/empty`, `view/open`, `view/no_app`,
  `theme/change`, `view_mode/change`, `hidden/toggle`, `settings/log_clear`.
- Never log key events, key contents, file contents, credentials, or full
  clipboard payloads. Paths may be logged as metadata.
- Settings log view shows newest first and offers Clear.

### Clipboard one-shot

- `copySelected()` writes one item to `ClipboardStore` and logs
  `clipboard/copy`.
- `pasteClipboard()` clears `ClipboardStore` only after the worker reports
  success.
- Failed paste leaves clipboard intact so the user can retry at another target.
- Settings clipboard viewer shows the current item and Clear button; clearing
  logs `clipboard/clear`.

### List/Grid views

- Persist `view_mode` as `list` or `grid`; default `list`.
- `FilesPage` keeps both `ListView` and `GridView`, showing one at a time. Both
  use shared selection state and call the same actions.
- Add `TileAdapter` with a `ThumbnailCache` keyed by absolute path and limited
  LRU size. Decoding runs on one background worker thread and posts bitmaps to
  the UI thread; tiles show a generic placeholder until the bitmap arrives and
  use a bind generation check to avoid stale images on recycled tiles.
- Thumbnail helper:
  - images: `BitmapFactory` with `inSampleSize`;
  - videos: `ThumbnailUtils.createVideoThumbnail(...)`;
  - APKs: `PackageManager` activity icon;
  - other files/folders: existing generic icons.
- Grid tiles show name and type/size; selection highlight matches list mode.
- Double-tap/double-click behaves the same in both modes.

## Files to add or modify

- Modify `FilesPage.java`: breadcrumbs, MainStorage, Settings pane, clipboard
  consumption, Log calls, List/Grid.
- Modify `Ui.java`: mutable theme palette and `ACCENT`.
- Modify `MainActivity.java`: apply saved theme before building views; apply
  settings in Theme/View changes via recreate.
- Add `AppLog.java`.
- Add `ExplorerState.java` and `ClipboardStore.java`.
- Add `ThumbnailCache.java` and `TileAdapter.java`.
- Modify `AndroidManifest.xml` only if an activity attribute changes.
- Modify `scripts/build-apk-nogradle.sh` only for version publication.
- Modify `tests/audit-port.sh` for v1.2 checks.
- Add `tests/AppLogTest.java` and `tests/ThemePaletteTest.java`.
- Update README, CHANGELOG, VERSIONS, docs, manual checklist.

## Verification

- JVM tests for AppLog sanitization/cap and theme palette values.
- Audit checks for breadcrumb reversal, Settings sections, no hardcoded
  `/storage/emulated/0/`, no key-logging APIs, one-shot clipboard clear,
  List/Grid mode, and log events.
- Build `Aetherix-Explorer-v1.2.0+3.apk` with source snapshot and SHA256SUMS.
- Manual checklist covers all UI flows and theme/view persistence.

## Decisions made here

- Third theme is Amber.
- MainStorage uses `Environment.getExternalStorageDirectory()`.
- Clipboard is in-app only and one-shot on successful paste.
- Settings is a rail item, not a bottom tab bar.
- Logs are named metadata events only; no key logging and no file contents.
- `app/start` is logged once per process, not on every recreate.
- Current folder, active pane, and pending clipboard survive Activity recreate;
  navigation history does not.
- Permission rows are read-only status plus one actionable system-settings
  button; Uri grants are informational.
- Hidden-files toggle is moved to Settings only; the path-row button is removed.
- Grid thumbnails are framework-only, decoded off the UI thread, with a bounded
  cache.

## Risks

- Runtime theme mutation requires all accent references to use `Ui.ACCENT`.
- Thumbnail decoding can stutter on large images; sampling and LRU bound it.
- Activity recreate resets transient explorer history but preserves settings.
- App log grows without bound unless trimming is enforced; cap is 1000 entries.
