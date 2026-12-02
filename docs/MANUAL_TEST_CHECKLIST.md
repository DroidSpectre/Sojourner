# Sojourner manual test checklist

Use this on the installed `v1.7.0+12` APK.

## Access

- [ ] Fresh install shows the grant panel, not the explorer.
- [ ] On Android 11+ / API 30+, **Grant file access** opens All-files settings;
      enabling it returns to the explorer.
- [ ] On API 26 through API 29, **Grant file access** requests legacy storage
      permissions; granting them returns to the explorer.
- [ ] Denying access leaves the grant panel visible.

## Locations and navigation

- [ ] Downloads is selected first.
- [ ] Rail order is MainStorage, Downloads, Images, Recycle Bin, removable
      volumes, then Settings at the bottom.
- [ ] After drilling into folders with breadcrumbs, tapping a rail icon opens
      that location's home path, not the last breadcrumb folder.
- [ ] Rail icons and labels are readable and the whole rail is visible without
      awkward empty space; top tool buttons all fit without right-edge clipping.
- [ ] With All-files access, an `SDCard` item opens the removable volume directly,
       without a SAF grant.
- [ ] With an SD card or USB OTG attached, direct rail items list the mounted
       removable volumes; no hardcoded volume path is needed.
- [ ] Without direct access, the SDCard rail item offers the SAF grant flow.
- [ ] The SAF grant targets the removable volume where supported; choosing the
       card root is rejected and choosing a subfolder works.
- [ ] After granting a document tree, the removable SD card contents appear.
- [ ] Files copy from internal storage to SDCard and back through both backends.
- [ ] Deleting from SDCard warns that deletion is permanent.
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

## Multi-select

- [ ] Long press enters selection mode.
- [ ] Tapping additional items toggles their selection.
- [ ] Select all selects all listed files/folders.
- [ ] Bulk Copy and Paste copies all selected items.
- [ ] Bulk Move removes originals after a successful paste.
- [ ] Bulk Delete confirms before deleting or trashing selected items.
- [ ] Share opens the Android share sheet with all selected items.
- [ ] Cancel clears the selection.

## Archives

- [ ] Opening a ZIP/TAR/GZ/BZ2/XZ/RAR file shows its entries in a virtual folder.
- [ ] Folder entries inside an archive can be navigated with breadcrumbs.
- [ ] Single-file GZ/BZ2/XZ archives expose one decompressed file.
- [ ] Extract archive writes entries to the entered destination path.
- [ ] Existing destination entries prompt Overwrite / Skip / Cancel.
- [ ] Encrypted archives prompt for a password.
- [ ] Traversal and unsupported symlink entries are rejected.
- [ ] Create archive produces ZIP, TAR, and TAR.GZ files from selected items.
- [ ] 7z and document viewers are not included in this revision.

## Copy and conflict choices

- [ ] Copy a small file, navigate elsewhere, and Paste it.
- [ ] Copy a large file; progress reports cumulative bytes and `file n of m`.
      The copy loop uses `CHUNK = 256 * 1024`.
- [ ] Copy a folder recursively; nested folders and files arrive.
- [ ] Paste where the name exists offers `Rename`, `Replace`, `Skip`, and
      `Cancel`, with no default destructive button.
- [ ] The conflict dialog shows all four choices and its Back/outside-tap Cancel
      does not leave the app stuck.

## Delete, Trash, and permanent delete

- [ ] Delete file asks `Move file to Trash?`; confirming moves it to Recycle Bin.
- [ ] Delete folder asks `Move folder to Trash?`; confirming moves the whole tree.
- [ ] Recycle Bin shows trashed items with original paths and also lists other
      apps' device-trash entries under `.Trash`.
- [ ] Device-trash entries are read-only: Restore and Delete forever show a
      read-only message and change nothing; Empty Trash affects only Sojourner's
      own indexed Trash.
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

- [ ] `v1.7.0+12` release directory contains APK, source archive, `INSTALL.txt`,
      and `SHA256SUMS`.
- [ ] `sha256sum -c SHA256SUMS` passes.
- [ ] `v1.0.0+1` release directory is unchanged.

## Sorting

- [ ] Sort button is immediately to the right of Refresh.
- [ ] Sort dialog lists No Sort, Name ▲/▼, Size ▲/▼, Date ▲/▼, and Type ▲/▼.
- [ ] Current sort is checked when the dialog opens.
- [ ] Selecting a mode applies it immediately; Cancel does not change it.
- [ ] Sort works in both List and Grid views.
- [ ] Sort applies to Trash entries.
- [ ] Sort mode persists across app restarts.
- [ ] No Sort preserves raw filesystem/index order.

## Settings, themes, and view modes

- [ ] Breadcrumbs show root→current and start scrolled right with the current
      folder visible; scrolling left reveals ancestors.
- [ ] Settings is the last rail item and opens the Settings pane.
- [ ] Hidden, Clear clipboard, Open system permissions, Save activity log,
      Share activity log, Copy activity log, and Clear activity log buttons are
      visible and spaced.
- [ ] Theme buttons show Teal, Purple, and Amber; Teal is default.
- [ ] Selecting a theme persists across restart and recreates the UI.
- [ ] List and Grid buttons persist; default is List.
- [ ] Grid shows thumbnails for images/videos/APKs and generic icons otherwise.
- [ ] Theme and view changes do not discard the current folder, active pane, or
      pending clipboard.
- [ ] Hidden files toggle lives only in Settings and persists.
- [ ] Permission rows show current status; Open system permissions opens
      system settings.
- [ ] All-files access row shows granted when direct volumes are available; the
      Removable SD card row shows whether the SAF grant exists.
- [ ] Clearing the SAF grant removes the SAF fallback until it is granted again.

## Activity log and clipboard

- [ ] Activity log shows named actions such as navigation, copy, trash,
      restore, view, theme, and hidden toggle.
- [ ] No key presses, key contents, file contents, or credentials appear in the
      log.
- [ ] Save activity log writes `/sdcard/Download/Sojourner/activity-log-<timestamp>.txt`.
- [ ] Share activity log opens the Android share sheet with the saved file.
- [ ] Copy activity log places text in the device clipboard; the in-app file
      clipboard is unchanged.
- [ ] Clear activity log empties the log.
- [ ] Copy sets one in-app clipboard item; Settings shows it.
- [ ] A successful paste consumes the clipboard; a failed paste leaves it.
- [ ] Clear clipboard empties it.
- [ ] Android device clipboard is never read or modified.

## Compatibility

- [ ] No network, Bluetooth, camera, notification, or foreground-service
      permission is requested.
- [ ] The app can browse shared storage but cannot open `/data/data/<app>`.
