# Sojourner

A standalone, local-only Android file explorer.

Package: `com.aetherix.explorer`  
Version: `1.1.0` (`versionCode=2`, release `v1.1.0+2`)

Sojourner is a focused file manager for this device. It was ported from the
stable LatchKey file explorer and keeps the single-pane layout, local locations,
breadcrumbs, selection, copy/paste, folder operations, and confirmation dialogs.
It has no LAN, Bluetooth, pairing, HTTP server, or cloud features.

## Features

- Rail locations: SDCARD/removable storage, MainStorage, Downloads, Images, and
  Recycle Bin.
- Full-height scrollable browser with Home, Back, Up, Forward, and Refresh.
- Breadcrumbs probe listability; folders that cannot be opened are red and
  disabled.
- Single tap selects a file or folder; Open or double-tap opens a folder or
  views a file with an installed Android app.
- Copy and Paste between local locations, including recursive folder copy;
  cumulative progress shows bytes and file count.
- Paste conflicts offer `Rename`, `Replace`, `Skip`, and `Cancel`.
- Hidden files can be toggled on/off; the choice persists.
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
file-manager justification and a release signing key. The v1.1 build uses a
local debug keystore and is intended for manual install.

## Trash

Trash lives at:

```text
/sdcard/Android/.Trash/com.aetherix.explorer/
```

It uses `index.tsv` for metadata and records the original path of every item.
Ordinary deletion is: `Delete → confirm → move to Trash`. Permanent deletion
requires either `Delete forever → confirm` or `Empty Trash → confirm`. A corrupt
or unwritable index blocks all Trash operations.

## Install

Release directory:

```text
/sdcard/Download/Aetherix-Explorer/releases/v1.1.0+2/
```

1. Tap `Aetherix-Explorer-v1.1.0+2.apk` and allow install from this source.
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
(cd /sdcard/Download/Aetherix-Explorer/releases/v1.1.0+2 && sha256sum -c SHA256SUMS)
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
