# Versions

| Version | Tag | Status | Release directory |
|---|---|---|---|
| 1.7.1 | `v1.7.1+13` | Current | `/sdcard/Download/Aetherix-Explorer/releases/v1.7.1+13/` |
| 1.7.0 | `v1.7.0+12` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.7.0+12/` |
| 1.6.0 | `v1.6.0+11` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.6.0+11/` |
| 1.5.1 | `v1.5.1+10` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.5.1+10/` |
| 1.5.0 | `v1.5.0+9` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.5.0+9/` |
| 1.4.1 | `v1.4.1+8` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.4.1+8/` |
| 1.4.0 | `v1.4.0+7` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.4.0+7/` |
| 1.2.3 | `v1.2.3+6` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.2.3+6/` |
| 1.2.2 | `v1.2.2+5` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.2.2+5/` |
| 1.2.1 | `v1.2.1+4` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.2.1+4/` |
| 1.2.0 | `v1.2.0+3` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.2.0+3/` |
| 1.1.0 | `v1.1.0+2` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.1.0+2/` |
| 1.0.0 | `v1.0.0+1` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1/` |

Each directory contains:

- `Aetherix-Explorer-<tag>.apk`
- `Aetherix-Explorer-<tag>-source.tar.gz`
- `INSTALL.txt`
- `SHA256SUMS`

`SHA256SUMS` is authoritative for artifact hashes. The source archive is an
exact snapshot of the project at build time, excluding `build/`, `.superpowers/`,
APKs, and keystores.

## v1.7.1

Apache-2.0 `LICENSE` + `NOTICE` (Droid Spectre citation, human-contribution + AI-disclosure); GitHub-ready README; `tools/aapt2`/`r8.jar` untracked (SDK-provided); no feature change vs 1.7.0.

## v1.7.0

Recycle Bin shows device trash from `.Trash` directories as read-only entries;
Sojourner's own indexed Trash keeps Restore/Delete forever/Empty Trash.

## v1.6.0

Rail navigation resets to each location's home path; adaptive rail/tool sizing;
main-first rail order. No BT/LAN or device-wide trash changes.

## v1.5.1

Fixed unselectable, undismissable paste/restore conflict dialogs; Back and
outside taps now cancel. Added a structural regression pin for the dialog bug.

## v1.5.0

Direct removable storage access through public volume APIs with a SAF fallback
when direct access is unavailable; Settings shows All-files and SAF grant status.
No hardcoded volume paths.

## v1.4.1

Fixed SAF SD root rejection guidance, single-stream compressed files, archive
temp cleanup, and archive extraction conflict choices.

## v1.4.0

Added SAF removable SD access, multi-select, and archive browse/create/extract
for ZIP, TAR/GZ/XZ, and RAR read. 7z and document viewers remain later.

## v1.2.3

Added persistent sort control next to Refresh with nine sort modes.

## v1.2.2

Fixed breadcrumb direction, Settings button visibility/spacing, file-view
launching, and added Save/Share/Copy activity-log actions.

## v1.2.1

Fixed Settings clipboard item type display and stale Settings pane state on
fresh launcher start.

## v1.2.0

Added Settings, themes, List/Grid thumbnails, device-agnostic MainStorage,
in-app activity log, one-shot clipboard, and reversed compact breadcrumbs.

## v1.1.0

Renamed to Sojourner. Added Trash/Restore/Empty Trash, hidden-file toggle,
Android-default viewing through a read-only provider, cumulative copy progress,
and final-review security/UI fixes.

## v1.0.0

Initial standalone local-only file explorer ported from LatchKey's Files page.
