# Aetherix-Explorer v1.2.3 design

Date: 2026-12-01

## Intent

Add a discoverable sort control next to Refresh, matching the sort menu seen in
the user's File Manager + screenshot: No Sort, Name ▲/▼, Size ▲/▼, Date ▲/▼,
Type ▲/▼.

Version: `1.2.3`, `versionCode=6`.

## Current behavior

- `FilesPage.listEntries()` hardcodes directories first, then case-insensitive
  name ascending.
- The same entry list feeds both List and Grid views.
- Trash entries come from `TrashIndex` and are not sorted.
- There is no sort preference and no toolbar control.

## Goals

- Add a Sort button immediately after Refresh in the explorer toolbar.
- Open a radio dialog with exactly the nine screenshot options.
- Apply the selected sort immediately and persist it.
- Apply sorting consistently to local folders, Trash entries, List, and Grid.
- Keep Java 7-style, framework-only, no subagents.

## Non-goals

- Search, filter, grouping by media type, or custom sort orders.
- Changing file operations, Trash behavior, themes, or viewer behavior.
- AndroidX or third-party UI libraries.

## Approaches considered

1. **Toolbar Sort button + radio dialog (chosen).** Matches the screenshot and
   sits next to Refresh as requested.
2. Settings-only selector — possible but not discoverable while browsing.
3. Overflow menu — no menu system exists; extra plumbing for no benefit.

## Design

### Toolbar

- Add a sixth teal icon button with glyph `⇅` after Refresh.
- Content description: `Sort files`.
- Button width matches existing toolbar buttons; tools row remains horizontal.
- Tapping the button opens the sort dialog.

### Sort modes

Persist in SharedPreferences `sojourner_prefs`, key `sort_mode`.

Values:

- `none` — raw filesystem/index order, no extra sorting.
- `name_asc`, `name_desc`
- `size_asc`, `size_desc`
- `date_asc`, `date_desc`
- `type_asc`, `type_desc`

Default: `name_asc`, preserving current behavior.

### Dialog

Use `AlertDialog.Builder.setSingleChoiceItems(...)` with labels:

```text
No Sort
Name ▲
Name ▼
Size ▲
Size ▼
Date ▲
Date ▼
Type ▲
Type ▼
```

- Current mode is checked.
- Selecting an item applies the mode, refreshes the explorer, logs
  `settings/sort_change` or `sort/change`, and dismisses.
- Cancel closes without changing the mode.

### Sorting rules

- Named sorts keep folders before non-folders.
- `name`: case-insensitive file name.
- `size`: `Entry.size`, with directories treated as size `0`.
- `date`: `Entry.mtime`.
- `type`: type rank (`dir`, `link`, `file`, `other`), then case-insensitive
  extension, then name.
- Descending modes reverse the comparator result but keep folders first.
- `none` preserves `File.listFiles()` / `TrashIndex` order.
- Sort applies to `listEntries()` results after hidden filtering and to Trash
  entries after index load.

### Files to modify

- `FilesPage.java`: toolbar button, dialog, sort preference, comparator.
- `tests/audit-port.sh`: v1.2.3 checks.
- `README.md`, `CHANGELOG.md`, `VERSIONS.md`, `docs/MANUAL_TEST_CHECKLIST.md`,
  `docs/DECISIONS.md`.
- Build script unchanged except version-driven artifact names.

## Verification

- Audit checks for `sort_mode`, all nine labels, `setSingleChoiceItems`,
  no `Collections.sort` hardcode without comparator, and button placement.
- Build `Aetherix-Explorer-v1.2.3+6.apk` with source snapshot and checksums.
- Manual checklist: choose each sort mode in List and Grid; verify Trash; verify
  persistence across restart; verify Cancel does not change the mode.

## Decisions made here

- Third toolbar button after Refresh is `⇅`.
- Default remains Name ▲.
- Folders stay first for all named sorts.
- No Sort means raw filesystem/index order.
- Sort selection applies immediately rather than requiring OK.

## Risks

- Raw filesystem order varies by filesystem and may look arbitrary; that is
  intentional for No Sort.
- Type sorting is approximate because Android has no single canonical type for
  every file; extension is a pragmatic fallback.
