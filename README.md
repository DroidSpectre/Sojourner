# Sojourner

**A standalone, local-only Android file explorer.**

**For phone owners who want a simple file manager:** Sojourner is a
standalone, local-only Android file explorer — no network, no account, no
server. Browse your internal storage, SD cards and USB drives, copy/move/
delete with confirmation, open archives, and recover deleted items from
its own Trash. (It started life as the LatchKey file explorer, minus all
the agent/network features — just the explorer.)

![Version](https://img.shields.io/badge/version-1.7.1%2B13-blue) ![License](https://img.shields.io/badge/license-Apache--2.0-green)

> **Current release:** [`v1.7.1+13`](https://github.com/DroidSpectre/Sojourner/releases/tag/v1.7.1%2B13)
> — download `Aetherix-Explorer-v1.7.1+13.apk` from Releases, verify with `SHA256SUMS`, then follow [Install](#install).

Package: `com.aetherix.explorer` · Version: `1.7.1` (`versionCode=13`)

## Why use it

- A fast, single-pane explorer for the phone's real shared storage — no server, no network, no account.
- Rail locations for removable SD/USB, MainStorage, Downloads, Images, Recycle Bin, opened archives, and Settings.
- Safe deletes (own Trash with Restore / Delete forever), archive browse/create (ZIP/TAR/GZ… + RAR read), and an activity log that never records file contents or credentials.
- Manual-install debug-signed builds (`INSTALL.txt` + `SHA256SUMS`); source snapshot per release.

## Status

- Version: **1.7.1** (`versionCode=13`)
- Download: GitHub Release `v1.7.1+13` — `Aetherix-Explorer-v1.7.1+13.apk` (SHA-256 `4c2f9e21a029d8d45c970af4cdbb3eafe706f4801b90c520865613a468ef2bed`) and `Aetherix-Explorer-v1.7.1+13-source.tar.gz`
- Verified with `sha256sum -c SHA256SUMS` and `bash tests/audit-port.sh final`; APK signed with the local debug key.
- Works on Android 8+ (API 26+); tested on current Samsung phones.
- Versioning: `versionCode` never repeats; earlier release directories are immutable. See [`VERSIONS.md`](VERSIONS.md).

Version bumps must update `next-version.properties` and `AndroidManifest.xml` together.

## Features

- Rail locations: removable SDCard volumes (direct or SAF fallback), MainStorage, Downloads, Images, Recycle Bin, opened archives, and Settings.
- Removable roots come from public Android storage APIs; SD cards and USB OTG devices open directly when All-files access is granted. A SAF document-tree grant remains the fallback when direct access is unavailable.
- Settings shows All-files (direct) access and the SAF removable grant status. MainStorage resolves through the device's shared-storage root with no hardcoded path.
- Full-height scrollable browser with Home, Back, Up, Forward, Refresh, and a Sort button offering No Sort, Name ▲/▼, Size ▲/▼, Date ▲/▼, and Type ▲/▼.
- Breadcrumbs fit their labels and render root→current; the view starts scrolled right so the current folder is on the right. Scrolling left reveals ancestors hidden behind it. Unlistable folders are red and disabled.
- Settings provides three themes (Teal default, Purple, Amber), List/Grid view switching, hidden-files toggle, permission status, clipboard viewer/clear, and activity-log view/clear.
- Single tap selects a file or folder; Open or double-tap opens a folder or views a file with an installed Android app (read-only `content://` provider; no built-in viewers).
- Copy/Paste between local locations including recursive folder copy with cumulative progress (256 KiB chunks). Paste conflicts offer Rename / Replace / Skip / Cancel. Clipboard is in-app only and one-shot.
- Long-press multi-select supports bulk Copy, Move, Delete, Share, and Archive. Grid view uses framework thumbnails for images, videos, and APKs.
- Archive viewer supports ZIP, TAR, GZ, BZ2, XZ, and RAR read/extract; creation supports ZIP, TAR, TAR.GZ. Safety rejects traversal, symlinks, >10,000 entries, >2 GiB uncompressed, compression ratio >200:1.
- Delete moves items to app-owned Trash after confirmation (Restore / Delete forever / Empty Trash). Oversized/cross-volume items warn that deletion is permanent. See [Trash](#trash).
- Activity log records named user actions/events/errors — never key presses, contents, or credentials. Save/Share/Copy/Clear from Settings.

## Permissions

Sojourner uses `MANAGE_EXTERNAL_STORAGE` on Android 11+ (API 30+) — enable **Allow access to manage all files** in system settings. On Android 8–10 (API 26–29) it requests `READ/WRITE_EXTERNAL_STORAGE` at runtime, with `requestLegacyExternalStorage` for compatibility. No root; cannot read other apps' private data.

> Google Play restricts `MANAGE_EXTERNAL_STORAGE`; public distribution needs a file-manager justification and a release signing key. Builds use a local debug keystore for manual install.

## Trash

```text
/sdcard/Android/.Trash/com.aetherix.explorer/
```

Indexed by `index.tsv` (records original path). Flow: `Delete → confirm → move to Trash`; permanent removal requires `Delete forever → confirm` or `Empty Trash → confirm`. A corrupt/unwritable index blocks all Trash operations. The Recycle Bin also lists other apps' `.Trash` directories **read-only** — Sojourner never restores/deletes another app's trash.

## Install

1. Download `Aetherix-Explorer-v1.7.1+13.apk` from the [v1.7.1+13 Release](https://github.com/DroidSpectre/Sojourner/releases/tag/v1.7.1%2B13) and verify:

   ```sh
   sha256sum -c SHA256SUMS
   ```

2. Copy the APK to the phone, tap it and allow installs from that source.
3. Open Sojourner, tap **Grant file access**; on Android 11+ enable **Allow access to manage all files** (older: grant storage permissions). The explorer appears after access is granted.

## For developers: building from source

No Gradle. From a checkout:

```sh
git clone https://github.com/DroidSpectre/Sojourner.git
cd Sojourner
bash scripts/build-apk-nogradle.sh
```

For a development rebuild of the same version: `OVERWRITE_RELEASE=1 bash scripts/build-apk-nogradle.sh` (see Developer notes below; end users don't need this).

Toolchain (override via environment variables):

| Variable | Default | Purpose |
|---|---|---|
| `JAVA_HOME` | JDK 17 | `javac`/`java` |
| `AAPT2` | `tools/aapt2` (Android SDK build-tools) | Resource compile/link |
| `R8JAR` | `tools/r8.jar` (Android SDK) | D8 dexing |
| `ANDROID_JAR` | SDK `platforms/android-35/android.jar` | Compile classpath |

`aapt2`/`r8.jar` are **not** committed; install Android SDK build-tools and point `AAPT2`/`R8JAR` at them, or drop copies in `tools/`. The debug signing key (`aetherix-explorer.keystore`) is local-only and gitignored — create your own with `keytool`. Node/`zip` are not required for the Explorer build itself. On-device publish defaults to `/sdcard/Download/Aetherix-Explorer/` when present; the APK is always left in `build/nogradle/`. Bundled jars (`libs/`, Apache-2.0/0BSD, junrar extraction-only) are listed in [`libs/LICENSES.md`](libs/LICENSES.md).

## Verify

```sh
bash tests/audit-port.sh final
bash tests/audit-port.sh java
sha256sum -c SHA256SUMS   # inside the release directory
```

Then run [`docs/MANUAL_TEST_CHECKLIST.md`](docs/MANUAL_TEST_CHECKLIST.md) on a device.

## Components

| Piece | Path | Purpose |
|---|---|---|
| UI | `MainActivity.java`, `FilesPage.java`, `TileAdapter.java` | Single-pane browser, rail, breadcrumbs, themes |
| File ops | `FileOps.java`, `DataStore*.java`, `SafDataStore.java` | Direct + SAF storage backends |
| Archives | `Archive*.java`, `ZipArchive.java`, `TarArchive.java`, `RarArchive.java` | Browse/extract/create with safety limits |
| Trash/clipboard | `TrashIndex.java`, `ClipboardStore.java` | Indexed Trash, one-shot clipboard |
| Provider | `SojournerFileProvider.java` | Read-only `content://` open-via-app |
| Build | `scripts/build-apk-nogradle.sh` | aapt2 + javac + D8 + zipalign + apksigner |
| Tests | `tests/*Test.java`, `tests/audit-port.sh` | Unit/regression checks |

See [`ARCHITECTURE.md`](ARCHITECTURE.md), [`docs/SECURITY.md`](docs/SECURITY.md), and [`CHANGELOG.md`](CHANGELOG.md).

## Security model

- Local-only: no network permissions, no server, no cloud. All-files access does not grant root or other apps' private data.
- Destructive ops confirm first; Trash is reversible until explicit permanent deletion. Archive extraction rejects traversal/symlinks and enforces entry/size/ratio caps.
- Content opens via a read-only provider through installed apps — Sojourner itself never renders untrusted documents.
- The activity log records actions/metadata only — never contents, keys, or credentials.
- Signing: debug key for manual installs only; use a dedicated release key (and Play declaration) before public distribution. See [`RELEASING.md`](RELEASING.md).

## Troubleshooting

| Symptom | Check |
|---|---|
| Explorer empty / permission denied | Grant All-files (or runtime storage) access in Settings; check removable-volume SAF grant fallback |
| SD/USB not opening directly | Enable All-files access, or grant SAF tree for that volume |
| Trash blocked | Index corrupt/unwritable — Sojourner blocks Trash ops by design; check storage permissions |
| App won't install | Allow installs from file manager; verify APK signature + `SHA256SUMS` |
| GitHub push rejected | Load `github-guardrails` (LatchKey toolkit) — see LatchKey `docs/github-toolkit/07-troubleshooting.md` |

## License

Apache License 2.0 — see [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE).
Copyright 2026 Droid Spectre and Sojourner contributors. The `NOTICE`
carries the required citation, human-contribution statement, and
AI-assistance disclosure. Bundled jars keep their own licenses
(Apache-2.0 / 0BSD / junrar extraction-only) — see [`libs/LICENSES.md`](libs/LICENSES.md).
