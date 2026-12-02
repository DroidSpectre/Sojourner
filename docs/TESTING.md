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
- `v12`, `v122`, `v123`, `v14`, `v141` — release-specific gates.
- `v14-data`, `v14-saf`, `v14-select`, `v14-archive`, `v14-ui` — v1.4 task gates.
- `v15` — v1.5 version, removable-store symbols, and hardcoded-volume checks.
- `v151` — v1.5.1 version gate and fixed-dialog release artifacts.
- `v160` — v1.6 version, rail-home reset, adaptive sizing, and rail order.
- `v170` — v1.7 version, device-trash discovery, and read-only guards.
- `dialogs` — regression pin: no dialog combines `setMessage()` with `setItems()`.
- `final` — all of the above.

## JVM tests

- `tests/FileOpsTest.java` — same-file, containment, symlink detection, entry
  type, directory size, allowed content paths, and directory writability.
- `tests/TrashIndexTest.java` — record round-trip, corrupt-index rejection,
  tab handling, and temp-file cleanup.
- `tests/ProviderPathTest.java` — allowed shared-storage/Trash paths and
  rejected private/traversal paths.
- `tests/StateTest.java` — ExplorerState and ClipboardStore round-trip.
- `tests/AppLogTest.java` — log sanitization, truncation, and field format.
- `tests/ThemePaletteTest.java` — theme names and accent values.
- `tests/DataItemTest.java`, `tests/DataStoreRegistryTest.java` — data model.
- `tests/ArchivePathsTest.java` — archive path traversal safety.
- `tests/ArchiveFormatDetectorTest.java` — magic-byte detection.
- `tests/ArchiveSmokeTest.java` — ZIP/TAR create, open, list, and extract round trip.
- `tests/RemovablePathsTest.java` — removable-root derivation and rejection of
  null, primary-looking, and non-app-specific paths.
- `dialogs` audit mode would have reported the two v1.5 paste/restore conflict
  dialogs that combined `setMessage()` with `setItems()` and rendered no choices.

Run directly:

```sh
javac -d /tmp/opencode/trash-test \
  android/app/src/main/java/com/aetherix/explorer/FileOps.java \
  android/app/src/main/java/com/aetherix/explorer/TrashIndex.java \
  android/app/src/main/java/com/aetherix/explorer/ExplorerState.java \
  android/app/src/main/java/com/aetherix/explorer/ClipboardItem.java \
  android/app/src/main/java/com/aetherix/explorer/ClipboardStore.java \
  android/app/src/main/java/com/aetherix/explorer/ThemePalette.java \
  android/app/src/main/java/com/aetherix/explorer/AppLog.java \
  android/app/src/main/java/com/aetherix/explorer/RemovablePaths.java \
  tests/FileOpsTest.java tests/TrashIndexTest.java tests/ProviderPathTest.java \
  tests/StateTest.java tests/AppLogTest.java tests/ThemePaletteTest.java \
  tests/RemovablePathsTest.java
java -cp /tmp/opencode/trash-test FileOpsTest
java -cp /tmp/opencode/trash-test TrashIndexTest
java -cp /tmp/opencode/trash-test ProviderPathTest
java -cp /tmp/opencode/trash-test StateTest
java -cp /tmp/opencode/trash-test AppLogTest
java -cp /tmp/opencode/trash-test ThemePaletteTest
java -cp /tmp/opencode/trash-test RemovablePathsTest
```

## Manual checks

See `docs/MANUAL_TEST_CHECKLIST.md`. It covers access, direct/SAF removable
storage, navigation, hidden toggle, copy conflicts, Trash flows, viewer
behavior, release artifacts, and compatibility.
