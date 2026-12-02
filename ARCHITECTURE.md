# Architecture

Sojourner is a single-Activity Android app. It has no server, pairing, LAN,
Bluetooth, cloud, or background service.

## Components

- `MainActivity` — storage-access gate and host for the explorer view. On API
  30+ it checks `Environment.isExternalStorageManager()` and opens All-files
  settings. On API 26–29 it requests legacy storage permissions and can open app
  details after permanent denial.
- `FilesPage` — the whole explorer UI and file-operation logic: width-adaptive
  rail and tool rows, rail locations with independent home paths, breadcrumbs
  with listability checks, selection, copy/paste, Trash operations, hidden
  toggle, progress, and details dialogs.
- `Ui` — small framework-only theme kit: colors, text, buttons, icons, cards.
- `FileOps` — pure-Java path helpers: same-file, containment, symlink detection,
  entry type, recursive size, allowed content paths, directory writability.
- `TrashIndex` — pure-Java `index.tsv` codec with atomic replacement. Metadata is
  Base64-escaped so names and paths with tabs or Unicode round-trip.
- `SojournerFileProvider` — read-only, non-exported `ContentProvider` used only
  for temporary `ACTION_VIEW` Uri grants. It validates absolute canonical paths
  against shared storage and the app Trash root.
- `AppLog` / `AppLogStore` — pure formatting plus app-private TSV persistence
  for named metadata events; capped at 1000 entries.
- `ExplorerState` / `ClipboardStore` — process-lifetime state for active pane,
  current folder, and the single in-app clipboard item.
- `ThemePalette` / `Ui.applyTheme` — three mutable accent palettes.
- `ThumbnailCache` / `TileAdapter` — bounded framework thumbnail cache and
  Grid-mode adapter; decoding runs on one background worker.
- `DataItem` / `DataStore` / `DataRegistry` / `LocalDataStore` / `SafDataStore` /
  `SafTreeStore` — typed file items with local and SAF backends; SAF tree URIs
  are persisted by `SafTreeStore`.
- `RemovablePaths` / `RemovableStore` — pure removable-root derivation plus
  public `StorageManager` volume discovery and SAF grant intents.
- `ArchiveService` / `ArchiveCreator` / `ArchiveHandle` — archive browsing,
  extraction, and creation over pure-Java backends.

## Data flow

### Delete

`Delete → confirm → TrashIndex record → move item into Trash → refresh`

If the item is over 100 MiB, on a different volume, or the index is
unreadable/unwritable, the app refuses to move and shows a permanent-delete
warning or error instead.

### Restore

`Restore → validate index/writability → move item to original path with conflict
handling → remove record → refresh`

### Empty Trash

`Empty Trash → count and size → confirm → writability preflight → delete all
trashed files → write empty index → refresh`

### Removable storage

`RemovableStore.volumes() → SDCard rail items → local or SAF DataStore`

Direct roots require All-files access. SAF is the fallback for volumes that
cannot be opened directly; the grant can target the removable volume where
supported, and root tree URIs are rejected.

### View

`select file → ACTION_VIEW content:// Uri → installed app`

No `file://` Uri is ever exposed. The provider is non-exported; temporary grants
flow from `FLAG_GRANT_READ_URI_PERMISSION`.

## Storage roots

- Trash: `/sdcard/Android/.Trash/com.aetherix.explorer/`
- Main storage: `Environment.getExternalStorageDirectory()`
- Removable storage: roots derived at runtime from `getExternalFilesDirs()` and
  `StorageManager.getStorageVolumes()`; no hardcoded volume UUIDs or raw scans.
  SAF document-tree grants provide the fallback path.
- Images: `DCIM`
- Downloads: shared `Download`

## Threading

File operations run on a worker thread. All view mutations, including the final
`refresh()`, are posted to the UI thread through `finish()`/`runOnUiThread`.
