# Aetherix-Explorer v1.5.0 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** Replace Sojourner's SAF-only removable-storage path with a direct all-files backend and SAF fallback for SD cards and USB OTG.

**Architecture:** A new `RemovableStore` derives mounted removable roots from public storage APIs; `FilesPage` creates SDCard rail items backed by either direct `File` paths or SAF tree URIs; existing `DataStore` operations handle copy/delete/archive unchanged.

**Tech Stack:** Android framework, Java 7-style, no AndroidX, aapt2/javac/D8 shell build.

**Spec:** `/root/Aetherix-Explorer/docs/superpowers/specs/2026-12-01-aetherix-explorer-v1.4-design.md` plus user-approved hybrid fix.

## Global Constraints

- Version `1.5.0`, `versionCode=9`.
- Package `com.aetherix.explorer`; title `Sojourner`.
- No lambdas, diamonds, AndroidX, native libraries, Shizuku requirement, or hardcoded `/storage/<uuid>`.
- Direct access requires `MANAGE_EXTERNAL_STORAGE`; SAF remains fallback.
- Release publishes APK + source snapshot + `INSTALL.txt` + `SHA256SUMS`.
- No commit unless explicitly requested; no subagents.

## Review Focus

- Removable roots must be derived from public APIs, not guessed paths.
- Direct and SAF SDCard locations must both list/copy/delete correctly.
- SAF fallback should target the removable volume via `createOpenDocumentTreeIntent()` where available.
- Settings must clearly show direct/SAF/not-granted status.
- Prior release artifacts must remain unchanged.

---

### Task 1: Version gate and audit pins

- [x] Record v1.4.1 baseline.
- [x] Add `v15` audit mode requiring version 9/1.5.0, `getExternalFilesDirs`, `getStorageVolumes`, `createOpenDocumentTreeIntent`, `RemovableStore`, no raw `/storage/` scan.
- [x] Bump properties/manifest and update current version checks.

### Task 2: Pure path helper and tests

**Files:** `RemovablePaths.java`, `tests/RemovablePathsTest.java`

- [x] Write failing tests: derive `/storage/ABCD-1234` from `/storage/ABCD-1234/Android/data/com.aetherix.explorer/files`; reject null, primary-looking paths when asked, and paths not under `/Android/data/<pkg>/files`.
- [x] Implement pure Java helper.
- [x] Run tests.

### Task 3: RemovableStore

**Files:** `RemovableStore.java`

- [x] Implement `hasDirect(Context)`, `volumes(Context)`, `hasSaf(Context)`, `safIntent(Context)`.
- [x] Use `getExternalFilesDirs(null)` as primary derivation and `StorageManager.getStorageVolumes()`/`StorageVolume.getDirectory()` where available.
- [x] Use mounted-state checks and `Environment.isExternalStorageManager(path)` where available.
- [x] Save SAF URI via existing `SafTreeStore`.

### Task 4: FilesPage rail and settings wiring

- [x] Replace single SDCard SAF location with direct volume locations plus SAF fallback.
- [x] Update `listEntries`, `canOpen`, `up`, `home`, and `Settings` status for direct SDCard paths.
- [x] Grant SAF button targets `RemovableStore.safIntent(...)`.
- [x] Verify audit/build.

### Task 5: Docs, final audit, release

- [x] Update README/CHANGELOG/VERSIONS/RELEASING/checklist.
- [x] Run audit final, JVM tests, build, badging, checksums, baseline verification.
- [x] Report handoff; no commit/push/install.

Follow-up: the conflict-dialog bug found during testing was fixed as v1.5.1
(`versionCode=10`, tag `v1.5.1+10`) so the published v1.5.0+9 release stayed
immutable. The `dialogs` audit mode is its regression pin.
