# Aetherix-Explorer v1.2.3 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a persistent sort control next to Refresh with the nine sort modes shown in the user's screenshot.

**Architecture:** `FilesPage` owns a sort preference and a shared comparator applied after hidden filtering and Trash index loading. A toolbar button opens a single-choice dialog. No new dependencies.

**Tech Stack:** Android framework only, Java 7-style source, aapt2/javac/D8, shell audit.

**Spec:** `/root/Aetherix-Explorer/docs/superpowers/specs/2026-12-01-aetherix-explorer-v1.2.3-design.md`

## Global Constraints

- Version `1.2.3`, `versionCode=6`.
- Package `com.aetherix.explorer`; title `Sojourner`.
- No lambdas, diamonds, AndroidX, or third-party runtime libraries.
- Default sort `name_asc`; persist key `sort_mode` in `sojourner_prefs`.
- Named sorts keep folders first; `none` preserves raw order.
- Each release publishes APK + exact source snapshot + `INSTALL.txt` + `SHA256SUMS`.
- No subagents and no commit unless explicitly requested.

## Review Focus

- Sort button must be next to Refresh and use all nine labels; pinned by audit.
- Sort must apply to List, Grid, and Trash; pinned by audit and manual checklist.
- Cancel must not change the mode; pinned by manual checklist.
- Default must remain Name ▲ to avoid changing existing behavior; pinned by audit.
- Prior release artifacts remain unchanged; pinned by final verification.

---

### Task 1: Version gate and audit pins

**Files:** `next-version.properties`, `AndroidManifest.xml`, `tests/audit-port.sh`

- [ ] **Step 1: Record v1.2.2 release checksums**

Run: `(cd /sdcard/Download/Aetherix-Explorer/releases/v1.2.2+5 && sha256sum * > /root/Aetherix-Explorer/.superpowers/sdd/2026-12-01-aetherix-explorer-v1.2/progress-v1.2.2-release.sha256)`
Expected: file created.

- [ ] **Step 2: Add failing v123 audit**

Add mode `v123` requiring version 6/1.2.3, `sort_mode`, `setSingleChoiceItems`, toolbar glyph `⇅`, all nine labels, `sortEntries(`, and `Collections.sort(` or `Arrays.sort(` with comparator. Require no `LanProxy`/`BtProxy`.

Run: `bash tests/audit-port.sh v123`
Expected: FAIL.

- [ ] **Step 3: Bump version and audit version checks**

Set version 6/1.2.3 in properties and manifest. Update scaffold/v122/final version and release path checks to current version.

- [ ] **Step 4: Verify audit state**

Run: `bash tests/audit-port.sh v123`
Expected: FAIL only on implementation symbols.

### Task 2: Sort control and comparator

**Files:** `FilesPage.java`

- [ ] **Step 1: Add sort state and toolbar button**

Add `sortMode` loaded from prefs, default `name_asc`. Add `sortButton` after `refreshButton` with glyph `⇅`.

- [ ] **Step 2: Add sort dialog**

On click, show `AlertDialog` with `setSingleChoiceItems` and nine labels in order. Selecting applies mode, persists it, logs `sort/change`, refreshes, dismisses. Cancel closes without change.

- [ ] **Step 3: Add comparator**

Implement `sortEntries(List<Entry>)` after entries are loaded. Use `Comparator<Entry>` with folder-first behavior, case-insensitive name, size, mtime, and type/extension ranking. For `none`, leave order untouched.

- [ ] **Step 4: Wire to local and Trash paths**

Apply sorting in `listEntries()` after local filtering and in the Trash branch after index load. Both List and Grid use the same sorted entries.

- [ ] **Step 5: Verify audit and build**

Run: `bash tests/audit-port.sh v123 && OVERWRITE_RELEASE=1 bash scripts/build-apk-nogradle.sh`
Expected: audit OK; build succeeds.

### Task 3: Docs, final audit, release pair

**Files:** docs, README, CHANGELOG, VERSIONS

- [ ] **Step 1: Update docs**

Document sort button, nine modes, persistence, folder-first rule, and No Sort behavior.

- [ ] **Step 2: Run full suite**

Run `audit final` and all JVM tests.
Expected: all pass.

- [ ] **Step 3: Final build and verification**

Build v1.2.3+6, verify badging, current/prior checksums, source archive exclusions.

- [ ] **Step 4: Handoff**

Report APK path, hashes, tests, and no commit/push/install.
