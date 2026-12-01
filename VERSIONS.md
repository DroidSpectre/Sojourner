# Versions

| Version | Tag | Status | Release directory |
|---|---|---|---|
| 1.1.0 | `v1.1.0+2` | Current | `/sdcard/Download/Aetherix-Explorer/releases/v1.1.0+2/` |
| 1.0.0 | `v1.0.0+1` | Previous, immutable | `/sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1/` |

Each directory contains:

- `Aetherix-Explorer-<tag>.apk`
- `Aetherix-Explorer-<tag>-source.tar.gz`
- `INSTALL.txt`
- `SHA256SUMS`

`SHA256SUMS` is authoritative for artifact hashes. The source archive is an
exact snapshot of the project at build time, excluding `build/`, `.superpowers/`,
APKs, and keystores.

## v1.1.0

Renamed to Sojourner. Added Trash/Restore/Empty Trash, hidden-file toggle,
Android-default viewing through a read-only provider, cumulative copy progress,
and final-review security/UI fixes.

## v1.0.0

Initial standalone local-only file explorer ported from LatchKey's Files page.
