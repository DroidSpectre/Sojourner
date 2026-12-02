# Aetherix-Explorer v1.2.2 design

Date: 2026-12-01

## Intent

Fix five on-device defects found in v1.2.1 screenshots and add three activity-log
export actions.

Version: `1.2.2`, `versionCode=5`.

## Root causes found

- Breadcrumbs were appended root→current, then reversed wholesale, putting `/`
  at the left before the current folder.
- `settingButton()` used `LinearLayout.LayoutParams(0, 36, 1f)` for buttons added
  to a vertical container. Width `0` collapsed standalone buttons; the height
  weight caused row overlap.
- `viewSelected()` used `Intent.resolveActivity()` as a gate. On API 30+
  package visibility can return null even when a viewer exists, so the app
  aborted before `startActivity()`.
- The Settings "Open system permissions" button existed but was collapsed by
  the same layout bug.
- There was no log save/share/copy action; only Clear existed, and it was also
  collapsed.

## Goals

- Breadcrumbs render root→current and the scroll view starts scrolled fully
  right, so the current folder is visible on the right and ancestors are hidden
  behind it; scrolling left reveals the path.
- Settings buttons have proper spacing and standalone buttons are visible.
- File opening calls `startActivity()` directly and handles
  `ActivityNotFoundException`; no false-negative resolver gate.
- Settings offers three activity-log actions: Save to Downloads, Share, and
  Copy to clipboard.
- Keep no key logging, no AndroidX, Java 7-style source, and framework-only
  dependencies.

## Non-goals

- Reading or managing device clipboard history.
- Built-in viewers, editing, archive extraction, search/sort.
- New remote/LAN/BT/cloud features.
- Changing Trash, theme, or Grid behavior.

## Design

### Breadcrumbs

- Build breadcrumb chips in normal order: `/ → storage → emulated → 0 → Download`.
- After rendering, post `crumbScroll.fullScroll(View.FOCUS_RIGHT)` so the current
  folder is anchored on the right.
- The user scrolls left to reveal ancestor folders hidden behind the current.
- Unlistable paths remain red and disabled.

### Settings layout

- Split `settingButton` into:
  - `rowButton(...)` for horizontal button rows: width `0`, weight `1`, right
    margin.
  - `fullButton(...)` for standalone vertical buttons: `MATCH_PARENT` width,
    36dp height, top/bottom spacing.
- Add explicit vertical spacing between Appearance rows and subsequent
  sections.
- Ensure these are visible: Hidden files toggle, Clear clipboard, Open system
  permissions, Save activity log, Share activity log, Copy activity log, Clear
  activity log.

### File viewing

- Remove `intent.resolveActivity()` pre-check.
- Call `activity.startActivity(intent)` inside `try/catch
  ActivityNotFoundException`.
- On failure, log `view/no_app` and show `No app can open this file`.
- Keep the existing content Uri, MIME type, read Uri grant, and non-exported
  provider.
- No `<queries>` is required because `startActivity()` does not need package
  visibility the way `resolveActivity()` does.

### Activity log actions

All actions use the same log text retrieved from `AppLogStore.read(activity,
500)` and rendered newest-first, one entry per line.

- **Save activity log**: write the text to
  `/sdcard/Download/Sojourner/activity-log-<timestamp>.txt`, where `<timestamp>`
  is `yyyyMMdd-HHmmss`, show the saved path in status, and log
  `settings/log_save`.
- **Share activity log**: save the file first, then start `ACTION_SEND` with
  `EXTRA_STREAM` pointing at the same read-only `SojournerFileProvider` content
  Uri, MIME `text/plain`, and `FLAG_GRANT_READ_URI_PERMISSION`. Log
  `settings/log_share`.
- **Copy activity log**: use `ClipboardManager.setPrimaryClip(ClipData.newPlainText(
  "Sojourner activity log", text))`. This is text-only device clipboard use and
  does not touch the in-app file clipboard. Log `settings/log_copy`.
- **Clear activity log** remains and uses the visible full button.

The saved log lives in shared Downloads, which the existing provider already
allows. No new provider is needed.

## Files to add or modify

- `FilesPage.java`: breadcrumb order/scroll, Settings buttons, viewer fix, log
  actions.
- `AndroidManifest.xml`: no expected changes; verify provider remains present.
- `tests/audit-port.sh`: v1.2.2 checks and release path.
- `README.md`, `CHANGELOG.md`, `VERSIONS.md`, `docs/MANUAL_TEST_CHECKLIST.md`,
  `docs/DECISIONS.md`, `docs/SECURITY.md`, `docs/TESTING.md`, `RELEASING.md`.
- Build script unchanged except version-driven artifact name.

## Verification

- Audit checks for:
  - `fullScroll(View.FOCUS_RIGHT)` and root→current breadcrumb order;
  - no `resolveActivity`, presence of `ActivityNotFoundException`;
  - `fullButton(`, `rowButton(`, and all log action labels;
  - save path, `ACTION_SEND`, `ClipData.newPlainText`;
  - no key logging and no `ClipboardManager` in file-copy paths.
- Manual checklist:
  - current folder is on the right and path appears when scrolling left;
  - Settings buttons visible and spaced;
  - opening a text/image file launches an installed app;
  - Save/Share/Copy/Clear activity log actions work.

## Decisions made here

- Breadcrumbs are root→current with initial scroll to the right, not
  current-first at the left.
- Log export offers all three actions: Save, Share, Copy.
- Copy uses device clipboard for text only; the in-app file clipboard remains
  isolated and one-shot.
- Share reuses `SojournerFileProvider` after saving the log to Downloads.
- No resolver pre-check; direct `startActivity()` with exception handling.

## Risks

- OEM share sheets may handle `text/plain` differently; Save remains the
  reliable fallback.
- Device clipboard may be cleared by the system; Share/Save remain durable.
- Scrolling to the right must happen after layout; use a posted runnable.

## Self-review

No open questions remain. Timestamp format, share subject, button spacing values,
and error wording are builder-level details that do not change the design.
