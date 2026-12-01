# Sojourner manual test checklist

Use this on the installed `v1.1.0+2` APK.

## Access

- [ ] Fresh install shows the grant panel, not the explorer.
- [ ] On Android 11+ / API 30+, **Grant file access** opens All-files settings;
      enabling it returns to the explorer.
- [ ] On API 26 through API 29, **Grant file access** requests legacy storage
      permissions; granting them returns to the explorer.
- [ ] Denying access leaves the grant panel visible.

## Locations and navigation

- [ ] Downloads is selected first.
- [ ] SDCARD appears only if a removable volume is present and readable.
- [ ] MainStorage, Downloads, Images, and Recycle Bin open.
- [ ] Home, Back, Up, Forward, and Refresh work without redrawing the whole app.
- [ ] Breadcrumbs work for openable folders.
- [ ] An unlistable breadcrumb is red and cannot be clicked.
- [ ] The browser fills the available height and scrolls.

## Selection, hidden files, and actions

- [ ] Single tap selects a folder; it does not open it.
- [ ] Open or double-tap enters a selected folder.
- [ ] Double-tapping a file opens it with an installed Android app.
- [ ] If no app can open a file, the app shows `No app can open this file`.
- [ ] Hidden toggle is off by default and hides dotfiles.
- [ ] Hidden toggle persists across app restarts.
- [ ] Hidden files are included in folder copies even when display is off.
- [ ] Details shows location, path, selection, type, and clipboard.
- [ ] New folder creates a folder in the current location.

## Copy and conflict choices

- [ ] Copy a small file, navigate elsewhere, and Paste it.
- [ ] Copy a large file; progress reports cumulative bytes and `file n of m`.
      The copy loop uses `CHUNK = 256 * 1024`.
- [ ] Copy a folder recursively; nested folders and files arrive.
- [ ] Paste where the name exists offers `Rename`, `Replace`, `Skip`, and
      `Cancel`, with no default destructive button.

## Delete, Trash, and permanent delete

- [ ] Delete file asks `Move file to Trash?`; confirming moves it to Recycle Bin.
- [ ] Delete folder asks `Move folder to Trash?`; confirming moves the whole tree.
- [ ] Recycle Bin shows trashed items with original paths.
- [ ] Restore returns an item to its original path; conflicts offer
      Rename/Replace/Skip/Cancel.
- [ ] Delete forever asks `Delete forever?` and permanently removes one item.
- [ ] Empty Trash asks `Empty Trash?`, shows item count and size, then permanently
      deletes all items after confirmation.
- [ ] An oversized or cross-volume delete shows the permanent-delete warning.
- [ ] A corrupt `index.tsv` blocks Trash operations instead of deleting files.

## Viewer provider

- [ ] Open an image, PDF, text file, and ZIP with installed apps.
- [ ] Confirm no `file://` Uri is used.
- [ ] Confirm app-private paths under `/data/data` cannot be opened through the
      provider.

## Release artifacts

- [ ] `v1.1.0+2` release directory contains APK, source archive, `INSTALL.txt`,
      and `SHA256SUMS`.
- [ ] `sha256sum -c SHA256SUMS` passes.
- [ ] `v1.0.0+1` release directory is unchanged.

## Compatibility

- [ ] No network, Bluetooth, camera, notification, or foreground-service
      permission is requested.
- [ ] The app can browse shared storage but cannot open `/data/data/<app>`.
