# Phase 6 — Device QA and release acceptance

Phase 6 builds on Phase 5, which has a verified stably signed APK with Android `versionCode=124`. It remains a **preview** with package name `com.aistudio.textiletracker.txlmbt.businesspreview`; it is not a production release.

## Goals

- Improve custom navigation animation and selection feedback while respecting the Android animator duration setting and haptic preferences.
- Make page titles, subtitles and action targets usable with larger system font settings.
- Reduce per-cell animation overhead in large compact/fullscreen floor maps; retain lazy loading, selected-loom details and accurate beam status semantics.
- Regression-test restore integrity with a 90-loom / 121-beam / 242-TAKA factory dataset, including movement and TAKA audit history.
- Validate that the signed update installs over Phase 5 **without uninstalling** or losing Room records.

## On-device acceptance checklist

Install the latest successful **trusted push** artifact from the Phase 6 branch. Do not install an arbitrary PR build (which uses temporary signing). Export a backup before testing. Do not uninstall the Phase 5 preview.

### Navigation and accessibility

- [ ] Home → Beams → Looms → TAKAs → More navigation works and the selection marker follows.
- [ ] Repeatedly tapping the selected tab does not duplicate pages, jump to the top or clear entered form data.
- [ ] On Android with **Remove animations** / animation scale 0, page transitions do not slide.
- [ ] On Android with haptic feedback switched off, tab changes do not force haptics.
- [ ] Test default and enlarged font sizes (at least 1.3x): title, subtitle and primary header action remain reachable.
- [ ] Test dark and light system appearance: field errors, chart labels, colored loom statuses and dialogs remain readable.
- [ ] On a narrow phone and a tablet or large display, check navigation bottom dock versus tablet rail.

### Floor maps and registers

- [ ] Normal map shows 10/20/50/All, compact controls and **horizontal-only** paging.
- [ ] Fullscreen map shows **all 90 looms** in one vertically scrolling register without the compact Show limit.
- [ ] Zoom/change columns, select an available and mounted loom, then close/reopen the map.
- [ ] Scroll through the complete Beam register, Powerloom register and TAKA records; use search and quality/date filters.
- [ ] Observe actual data and smoothness; automated tests only prove list coverage and integrity, not real-device frame rate.

### Production and reporting

- [ ] Save a new TAKA with a normal date and automatically suggested editable number.
- [ ] Save a backdated TAKA with a custom number; verify it appears under the selected date in Reports.
- [ ] Try a duplicate number in the same month: verify rejection and no previously recorded TAKA changed.
- [ ] Confirm beam progress, produced TAKAs, meters and kilograms match the underlying records.
- [ ] Verify reports for Today, 7 days, 30 days and an inclusive historical custom date range.

### Factory Setup and data resilience

- [ ] Verify warping machine details, loom units, beam types, prefixes, galas and hamal rates still load.
- [ ] Export a full JSON backup to a location outside app-private storage.
- [ ] Verify the backup includes `beams`, `takas`, `beam_movements`, `taka_audit`, and other configured masters.
- [ ] Rehearse restore **only** on a separate disposable preview install/test dataset; never destroy real production data to test recovery.
- [ ] After updating the installed Phase 5 preview, verify existing loom assignments, beams, production entries, audits and corrections remain unchanged.

## Automated CI gates

- `:app:testDebugUnitTest` includes Room transactional integrity, upgrade/migration coverage, corrupted-backup rejection, large dataset backup/restore round-trip, chart date calculations, and Compose UI smoke checks.
- `:app:assembleDebug` compiles the Android app. `apksigner verify` and pinned certificate SHA-256 check require the persistent preview signing key.
- `aapt` confirms Android package `com.aistudio.textiletracker.txlmbt.businesspreview` and version code equal to monotonically increasing `GITHUB_RUN_NUMBER`.
- Only a green trusted push builds a downloadable `TextileTracker-BusinessEdition-StablySigned-APK` artifact.

## Not covered by CI

CI builds and unit/UI tests do **not** measure actual device frame rate or guarantee zero clipped text at all fonts/sizes. These checks require testing on a physical device. Phase 6 should not be merged to `main` until manual review is accepted.

## Release decision

Keep the stacked Phase 6 PR as **draft** until the signed APK, device test and data-retention checks pass. Do **not** convert preview signing into a production release certificate or change the app's package name as part of this phase.
