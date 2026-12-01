# Security notes

## Permission boundary

Sojourner uses All-files access on API 30+ and legacy storage permissions on
API 26–29. It does not use root and cannot access other apps' private data.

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

## Release artifacts

The debug keystore is excluded from source archives and from git. Public
distribution requires a release key and a Play All-files access declaration.
