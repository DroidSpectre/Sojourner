# Decisions and deferred work

This file records decisions made during implementation and review. It is the
authoritative record because this project has no git history for earlier
sessions.

## Project decisions

- Direct port of LatchKey's Files page was chosen over a clean-room rewrite or
  shared library extraction.
- Package is `com.aetherix.explorer`; project directory remains
  `Aetherix-Explorer`.
- User-visible title changed from Wayfarer to Sojourner to avoid an existing
  shopping app name collision.
- Build remains Gradle-free and framework-only: no AndroidX or third-party
  runtime libraries.
- minSdk is 26 with legacy storage permission fallback; minSdk 30 was rejected.
- v1.1 uses a dedicated debug keystore for development; public signing is a
  later gate.

## Trash decisions

- Trash root is `/sdcard/Android/.Trash/com.aetherix.explorer/`.
- Metadata is `index.tsv` handled by a pure-Java `TrashIndex` codec, not Android
  JSON, so it is JVM-testable.
- Delete-to-Trash writes the index record first and rolls it back if the move
  fails.
- Corrupt or unwritable index blocks Restore, Delete forever, Empty Trash, and
  new delete-to-Trash operations.
- Index writes are atomic via temp file plus replace.
- Size warning threshold is 100 MiB or different `FileStore` identity. Directory
  size is a recursive sum that skips symlinks and unreadable children.
- Trash listing is flat; trashed folders are restored before browsing.

## Viewer decisions

- Files open with installed Android apps through `ACTION_VIEW`.
- The provider is non-exported with temporary Uri grants. The earlier exported
  design was rejected as a permission escalation.
- Provider paths are absolute and canonicalized against shared storage and the
  app Trash root. No `file://` Uri is exposed.
- No built-in PDF, DOCX, text, image, or archive viewers are included.

## Audit/tooling rulings

- No git repo existed during implementation, so a manual ledger recorded
  progress instead of SDD git scripts.
- Android `android.jar` did not expose `File.getStore()`; `Files.getFileStore()`
  is used, and failures fall back to the safe permanent-delete warning.
- The audit helper was split into fixed-string `absent()` and regex
  `absent_re()`.
- `OVERWRITE_RELEASE=1` permits development rebuilds of the current version but
  not changes to earlier release directories.

## Deferred minors

- Trash meta/details omit trash date and size; `Selected:` shows a UUID rather
  than the item name.
- `deleteForeverSelected()` returns silently on a corrupt index instead of
  showing the same toast as other Trash operations.
- The v1 baseline checksum file is in the v1.1 workspace instead of the plan's
  documented v1 workspace path.
- `FileOpsTest` directory-size case is weaker than intended, and
  `TrashIndexTest` lacks a Unicode round-trip case.
- The audit still relies on string-presence checks for some Trash/view
  properties despite JVM tests for codec/path safety.

## Reviewer declined-to-judge items

These were deliberately outside the approved scope: built-in viewers, editing,
archive extraction, search/sort/move/undo, remote features, root/private-data
access, Play policy, Java-style details, flat Trash, 100 MiB threshold, stored
sizes, debug keystore password, and cosmetic/internal details.
