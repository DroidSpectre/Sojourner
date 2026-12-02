# Sojourner

A standalone, local-only Android file explorer.

Package: `com.aetherix.explorer`  
Version: `1.7.0` (`versionCode=12`, release `v1.7.0+12`)

Sojourner is a focused file manager for this device. It was ported from the
stable LatchKey file explorer and keeps the single-pane layout, local locations,
breadcrumbs, selection, copy/paste, folder operations, and confirmation dialogs.
It has no LAN, Bluetooth, pairing, HTTP server, or cloud features.

## Features

- Rail locations: removable SDCard volumes (direct or SAF fallback),
  MainStorage, Downloads, Images, Recycle Bin, opened archives, and Settings.
- Removable roots come from public Android storage APIs; SD cards and USB OTG
  devices open directly when All-files access is granted. A SAF document-tree
  grant remains the fallback when direct access is unavailable.
- Settings shows All-files (direct) access and the SAF removable grant status.
- MainStorage resolves through the device's shared-storage root with no
  hardcoded path.
- Full-height scrollable browser with Home, Back, Up, Forward, Refresh, and a
  Sort button offering No Sort, Name ▲/▼, Size ▲/▼, Date ▲/▼, and Type ▲/▼.
- Breadcrumbs fit their labels and render root→current; the view starts
  scrolled right so the current folder is on the right. Scrolling left reveals
  ancestors hidden behind it. Unlistable folders are red and disabled.
- Settings provides three themes (Teal default, Purple, Amber), List/Grid view
  switching, hidden-files toggle, permission status, clipboard viewer/clear,
  and activity-log view/clear.
- Single tap selects a file or folder; Open or double-tap opens a folder or
  views a file with an installed Android app.
- Copy and Paste between local locations, including recursive folder copy;
  cumulative progress shows bytes and file count.
- Paste conflicts offer `Rename`, `Replace`, `Skip`, and `Cancel`.
- Clipboard is in-app only and one-shot: a successful paste consumes the copied
  item; failed pastes leave it available.
- Long-press multi-select supports bulk Copy, Move, Delete, Share, and Archive.
- Grid view uses framework-generated thumbnails for images, videos, and APKs.
- Archive viewer supports ZIP, TAR, GZ, BZ2, XZ, and RAR read/extract.
- Archive creation supports ZIP, TAR, and TAR.GZ from selected items.
- Archive safety rejects traversal, symlinks, over 10,000 entries, over 2 GiB
  uncompressed, and compression ratios over 200:1.
- 7z, document viewers, and WebView remain planned for a later revision.
- Activity log records named user actions, app events, and errors. It never
  records key presses, key contents, file contents, or credentials.
- Settings can Save the activity log to Downloads, Share it through Android,
  Copy it as text, or Clear it.
- Hidden files can be toggled on/off in Settings; the choice persists.
- Delete moves items to an app-owned Trash after confirmation. Recycle Bin
  offers Restore, Delete forever, and Empty Trash.
- Oversized or cross-volume items warn that deletion is permanent.
- Content is opened through Android default apps via a read-only `content://`
  provider; no built-in PDF, DOCX, archive, or text viewers.
- Chunked copy with progress; chunk size is 256 KiB.

## Permissions

Sojourner uses `MANAGE_EXTERNAL_STORAGE` on Android 11+ (API 30+) and asks you
to enable **Allow access to manage all files** in system settings. On Android
8–10 (API 26–29) it requests `READ_EXTERNAL_STORAGE` and
`WRITE_EXTERNAL_STORAGE` at runtime. It also sets
`android:requestLegacyExternalStorage="true"` for compatibility.

Sojourner does not use root and cannot read another app's private data.

Google Play restricts `MANAGE_EXTERNAL_STORAGE`; public distribution needs a
file-manager justification and a release signing key. Builds use a local debug
keystore and are intended for manual install.

## Trash

Trash lives at:

```text
/sdcard/Android/.Trash/com.aetherix.explorer/
```

It uses `index.tsv` for metadata and records the original path of every item.
Ordinary deletion is: `Delete → confirm → move to Trash`. Permanent deletion
requires either `Delete forever → confirm` or `Empty Trash → confirm`. A corrupt
or unwritable index blocks all Trash operations.

Recycle Bin also lists device trash found under `.Trash` directories (for
example other apps' bins such as Gallery). Those items are read-only: Sojourner
does not restore, delete, or modify another app's trash. `Empty Trash` affects
only Sojourner's own indexed Trash.

## Install

Release directory:

```text
/sdcard/Download/Aetherix-Explorer/releases/v1.7.0+12/
```

1. Tap `Aetherix-Explorer-v1.7.0+12.apk` and allow install from this source.
2. Open Sojourner.
3. Tap **Grant file access**.
4. On Android 11+, enable **Allow access to manage all files**. On older
   versions, grant the requested storage permissions.
5. The file explorer appears after access is granted.

## Build

```sh
cd /root/Aetherix-Explorer
bash scripts/build-apk-nogradle.sh
```

For a development rebuild of the same version:

```sh
OVERWRITE_RELEASE=1 bash scripts/build-apk-nogradle.sh
```

The build uses aapt2, javac, D8, zipalign, and apksigner without Gradle. Each
versioned release contains the APK, an exact source snapshot, `INSTALL.txt`,
and `SHA256SUMS`. Earlier release directories are never modified. The source
archive excludes the debug keystore.

## Verify

```sh
bash tests/audit-port.sh final
(cd /sdcard/Download/Aetherix-Explorer/releases/v1.7.0+12 && sha256sum -c SHA256SUMS)
```

## Documentation

- `ARCHITECTURE.md` — components, data flows, and threading.
- `CHANGELOG.md` — release history.
- `VERSIONS.md` — version/artifact ledger.
- `RELEASING.md` — build, verify, and publish procedure.
- `docs/DECISIONS.md` — implementation and review decisions.
- `docs/SECURITY.md` — permission/provider/destructive-operation boundary.
- `docs/TESTING.md` — automated and manual test guide.
- `docs/MANUAL_TEST_CHECKLIST.md` — on-device checklist.

See `docs/MANUAL_TEST_CHECKLIST.md` for the on-device checklist.
