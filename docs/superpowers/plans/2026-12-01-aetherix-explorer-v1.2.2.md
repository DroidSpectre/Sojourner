# Aetherix-Explorer v1.2.2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix breadcrumb direction, Settings button layout, file viewing, and permission visibility; add Save/Share/Copy activity-log actions.

**Architecture:** All changes stay in `FilesPage` plus audit/docs; no new providers or dependencies. Breadcrumbs render root→current and scroll right. Settings uses separate row/full button helpers. Viewer uses direct `startActivity()`. Log export reuses the existing read-only provider after saving to Downloads.

**Tech Stack:** Android framework only, Java 7-style, aapt2/javac/D8, shell audit.

**Spec:** `/root/Aetherix-Explorer/docs/superpowers/specs/2026-12-01-aetherix-explorer-v1.2.2-design.md`

## Global Constraints

- Version `1.2.2`, `versionCode=5`.
- Package `com.aetherix.explorer`; title `Sojourner`.
- No lambdas, no diamonds, no AndroidX/third-party runtime libraries.
- No key logging; text-clipboard copy is allowed only for activity log.
- Each release publishes APK + exact source snapshot + `INSTALL.txt` + `SHA256SUMS`; prior releases immutable.
- Do not commit unless explicitly requested.

## Review Focus

- Current folder must be visible on the right after layout; pinned by audit.
- Standalone Settings buttons must be visible; pinned by audit.
- Viewer must not false-negative on resolver; pinned by audit.
- All three log actions must exist and avoid file clipboard; pinned by audit.
- Prior releases and source archives remain intact; pinned by final verification.

---

### Task 1: Version gate and audit pins

**Files:** `next-version.properties`, `AndroidManifest.xml`, `tests/audit-port.sh`

- [ ] **Step 1: Record v1.2.1 release checksums**

Run: `(cd /sdcard/Download/Aetherix-Explorer/releases/v1.2.1+4 && sha256sum * > /root/Aetherix-Explorer/.superpowers/sdd/2026-12-01-aetherix-explorer-v1.2/progress-v1.2.1-release.sha256)`
Expected: file created.

- [ ] **Step 2: Add failing v122 audit**

Add mode `v122` requiring version 5/1.2.2, `fullScroll(View.FOCUS_RIGHT)`, no `resolveActivity`, `ActivityNotFoundException`, `fullButton(`, `rowButton(`, `Save activity log`, `Share activity log`, `Copy activity log`, `ACTION_SEND`, `ClipData.newPlainText`, and no `ClipboardManager` in file-copy paths.

Run: `bash tests/audit-port.sh v122`
Expected: FAIL.

- [ ] **Step 3: Bump version and update audit version checks**

Set version 5/1.2.2 in properties/manifest. Update scaffold/v122/final version and release path checks.

- [ ] **Step 4: Verify audit**

Run: `bash tests/audit-port.sh v122`
Expected: FAIL only on implementation symbols.

### Task 2: Breadcrumb direction and Settings layout

**Files:** `FilesPage.java`

- [ ] **Step 1: Implement crumb order/scroll**

Render root→current, then post `crumbScroll.fullScroll(View.FOCUS_RIGHT)` after breadcrumbs are added. Keep red/disabled unlistable behavior.

- [ ] **Step 2: Split Settings button helpers**

Add `rowButton(...)` for horizontal rows and `fullButton(...)` for vertical standalone buttons with `MATCH_PARENT` width and vertical spacing. Replace all standalone `settingButton(...)` calls with `fullButton(...)` and row calls with `rowButton(...)`.

- [ ] **Step 3: Verify audit**

Run: `bash tests/audit-port.sh v122`
Expected: breadcrumb/layout checks pass; viewer/log checks still fail.

### Task 3: Viewer and log actions

**Files:** `FilesPage.java`, `README.md`, docs

- [ ] **Step 1: Fix viewer**

Remove `resolveActivity()` pre-check. Wrap `activity.startActivity(intent)` in `try/catch ActivityNotFoundException`; keep `view/no_app` log and toast on failure.

- [ ] **Step 2: Add log actions**

Add three full buttons:
  - Save activity log: write 500 newest lines to `/sdcard/Download/Sojourner/activity-log-yyyyMMdd-HHmmss.txt`.
  - Share activity log: save, then `ACTION_SEND` with content Uri from `SojournerFileProvider`, `text/plain`, read Uri grant.
  - Copy activity log: `ClipboardManager.setPrimaryClip(ClipData.newPlainText("Sojourner activity log", text))`.
Log `settings/log_save`, `settings/log_share`, `settings/log_copy`.

- [ ] **Step 3: Verify audit and build**

Run: `bash tests/audit-port.sh v122 && OVERWRITE_RELEASE=1 bash scripts/build-apk-nogradle.sh`
Expected: audit OK; build succeeds.

### Task 4: Docs, final audit, release pair

**Files:** docs/README/CHANGELOG/VERSIONS/checklist

- [ ] **Step 1: Update documentation**

Document v1.2.2 fixes, breadcrumb behavior, visible Settings buttons, viewer behavior, and log Save/Share/Copy.

- [ ] **Step 2: Run full suite**

Run: `bash tests/audit-port.sh final` plus all JVM tests.
Expected: all pass.

- [ ] **Step 3: Build and verify artifacts**

Run final build, badging, current/prior checksums, and source archive exclusion check.
Expected: code 5/name 1.2.2; prior releases unchanged.

- [ ] **Step 4: Report handoff**

Report APK path, hashes, tests, and that no commit/push/install occurred.
