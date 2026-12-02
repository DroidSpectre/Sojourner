# Security notes

## Permission boundary

Sojourner uses All-files access on API 30+ and legacy storage permissions on
API 26–29. It does not use root and cannot access other apps' private data.

## Removable storage boundary

- Removable roots come from `getExternalFilesDirs()` and
  `StorageManager.getStorageVolumes()`; the app never guesses or scans raw
  `/storage/<uuid>` paths.
- Direct browsing requires All-files access. SAF is a fallback through a
  user-selected document tree, and root tree URIs are rejected.
- Destructive operations still apply `FilesPage.protectedPath()` deny-list
  checks to storage roots.

## Content provider

`SojournerFileProvider` is non-exported. Temporary read grants are created with
`FLAG_GRANT_READ_URI_PERMISSION` for `ACTION_VIEW`. The provider:

- opens files only in `MODE_READ_ONLY`;
- rejects non-absolute or non-allowed paths;
- canonicalizes against shared storage and the app Trash root;
- rejects writes, inserts, updates, and deletes.

The earlier exported-provider design was rejected because it would let any
installed app read shared storage using Sojourner's All-files grant.

## Destructive operations

- Delete confirms before moving an item to Trash.
- Delete forever and Empty Trash each require a separate non-dismissable
  confirmation.
- A corrupt or unwritable Trash index blocks Trash operations.
- Protected storage roots cannot be deleted.
- Oversized or cross-volume items warn that deletion is permanent.

## Archive boundary

Archive extraction enforces safe relative paths, rejects absolute paths and
`..` traversal, rejects symlink entries, and caps entry count, uncompressed
size, and compression ratio. Encrypted ZIP/RAR archives require explicit
password entry. No archive contents are logged.

## Activity logging

The in-app log records named metadata events: navigation, copy, Trash, viewer,
theme, hidden toggle, clipboard clear, permission results, and errors. It does
not install key/IME listeners and never records key presses, key content, file
contents, credentials, or base64 payloads. The log is app-private and capped at
1000 entries. The log can be saved to shared Downloads, shared via Android, or
copied as plain text; only the Copy action touches the device clipboard, and it
never carries file clipboard items.

## Release artifacts

The debug keystore is excluded from source archives and from git. Public
distribution requires a release key and a Play All-files access declaration.
