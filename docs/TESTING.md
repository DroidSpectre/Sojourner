# Testing

## Automated checks

```sh
bash tests/audit-port.sh final
```

The audit composes structural modes:

- `scaffold` — project layout, manifest, version, permissions.
- `ui` — theme-kit API and Java-style constraints.
- `files` — local-only FilesPage and required operations.
- `shell` — permission gate and explorer host.
- `java` — compiles and runs the JVM tests.
- `trash` — Trash codec and operation wiring.
- `v11` — version/rename/source-snapshot gate.
- `view` — provider, ACTION_VIEW, and hidden toggle wiring.
- `minors` — deferred-minor fixes.
- `final` — all of the above.

## JVM tests

- `tests/FileOpsTest.java` — same-file, containment, symlink detection, entry
  type, directory size, allowed content paths, and directory writability.
- `tests/TrashIndexTest.java` — record round-trip, corrupt-index rejection,
  tab handling, and temp-file cleanup.
- `tests/ProviderPathTest.java` — allowed shared-storage/Trash paths and
  rejected private/traversal paths.

Run directly:

```sh
javac -d /tmp/opencode/trash-test \
  android/app/src/main/java/com/aetherix/explorer/FileOps.java \
  android/app/src/main/java/com/aetherix/explorer/TrashIndex.java \
  tests/FileOpsTest.java tests/TrashIndexTest.java tests/ProviderPathTest.java
java -cp /tmp/opencode/trash-test FileOpsTest
java -cp /tmp/opencode/trash-test TrashIndexTest
java -cp /tmp/opencode/trash-test ProviderPathTest
```

## Manual checks

See `docs/MANUAL_TEST_CHECKLIST.md`. It covers access, navigation, hidden
toggle, copy conflicts, Trash flows, viewer behavior, release artifacts, and
compatibility.
