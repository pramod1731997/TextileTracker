# 🧵 Textile Tracker

**Offline-first Android management for warping, powerlooms, beams and grey-fabric production.**

Textile Tracker helps a textile factory record the journey from a newly warped beam to a loom assignment and finished **TAKAs (fabric cuts)**. It combines practical factory registers with production tracking, searchable records and a colorful, touch-friendly interface.

**Platform:** Android · **Built with:** Kotlin, Jetpack Compose, Material 3 and Room · **Status:** Active development / device-tested preview

> [!IMPORTANT]
> The latest **Vibrant Factory Experience** is on the development branch, **not yet merged into `main`**. The default branch contains an earlier version of the app. Keep this distinction in mind when building or downloading an APK.

## Highlights

| Workspace | What it does |
| --- | --- |
| **Home dashboard** | Displays today's recorded TAKAs, meters and kilograms, with colorful operational summaries and quick actions. |
| **Warping Hall / Beam Management** | Create and track beams, view recorded workflow states, warehouse movements, loom placement, planned cuts and production progress. |
| **Powerloom floor** | View looms by unit, filter assignments, choose compact horizontal pages, or expand into an all-looms register-style grid. |
| **TAKA production** | Record meters and weight, use an automatically suggested **editable TAKA number**, and enter a **backdated production date**. |
| **Beam, Loom & TAKA registers** | Search and inspect linked records, beam progress, assignments and saved production details. |
| **Factory Setup** | Maintain warping machines, loom units, beam/fabric qualities, prefixes, galas, workers and applicable rates. |
| **Reports & analytics** | View daily production, compare recorded fabric qualities and select historical reporting periods. |
| **History & backups** | Maintain movement/correction history and export or restore an offline JSON backup. |

The colorful preview supports light/dark appearance, compact navigation and reduced-motion preferences. Production and assignment metrics are based on locally saved records—not simulated machine telemetry.

## Current development version

| Track | Branch / link | Notes |
| --- | --- | --- |
| Default repository code | [`main`](https://github.com/pramod1731997/TextileTracker/tree/main) | Earlier baseline; does **not** yet contain the complete colorful preview. |
| Latest preview source | [`feat/vibrant-factory-experience`](https://github.com/pramod1731997/TextileTracker/tree/feat/vibrant-factory-experience) | Builds on the preceding safety, navigation, registers, reporting, polishing and Warping Hall branches. |
| **Next design step (review)** | [`feat/vibrant-advanced-registers`](https://github.com/pramod1731997/TextileTracker/tree/feat/vibrant-advanced-registers) | Responsive Full TAKA Register and Powerlooms & Cuts advanced editor polish; **not merged or device-approved**. |
| **Current form refinement (draft)** | [`feat/vibrant-beam-factory-editors`](https://github.com/pramod1731997/TextileTracker/tree/feat/vibrant-beam-factory-editors) | Batch-safe New Beam flow and Factory Setup editor polish; **not merged**. |
| Review | [PR #17 — Vibrant Factory Experience](https://github.com/pramod1731997/TextileTracker/pull/17) | Draft, not merged. |
| Verified CI build | [GitHub Actions run #44536935522](https://github.com/pramod1731997/TextileTracker/actions/runs/44536935522) | Successful trusted-push build; preview `versionCode 146`. |

**APK distribution:** On the verified workflow run, open **Artifacts** and download `TextileTracker-BusinessEdition-StablySigned-APK`. Access requires permission to this private repository. GitHub Actions artifacts are retained for a limited period.

**Preview Android application ID:** `com.aistudio.textiletracker.txlmbt.businesspreview`

This preview is deliberately separate from the production application ID, `com.aistudio.textiletracker.txlmbt`, so their local databases do not automatically mix.

## Install or update the preview

1. **Export a JSON backup** from the installed preview before testing a new APK. Keep a copy outside the app's private storage.
2. Download the **StablySigned** artifact from a **successful trusted push run**, not a temporary-key pull-request build.
3. Install the APK over the existing `.businesspreview` app. Do **not** uninstall first.
4. Confirm that existing machines, beams, loom assignments, TAKAs, movement history and prefixes are still present.

For an in-place update, Android requires the **same application ID**, **same signing certificate** and an acceptable **higher version code**. The trusted preview workflow verifies these. The preview signing certificate SHA-256 is:

```text
D8:C2:B1:53:C8:80:C2:99:C0:39:74:07:47:02:86:72:67:25:C2:16:69:80:FF:62:58:E8:00:06:31:7E:40:F7
```

> [!CAUTION]
> An APK signed with an older temporary key **cannot update** the stably signed preview in place. Do not uninstall an app holding important records until you have successfully exported and checked a backup. The preview signing identity is **not** a production release key.

See the [preview signing and backup guide](https://github.com/pramod1731997/TextileTracker/blob/feat/vibrant-factory-experience/docs/PHASE0_RELEASE_SAFETY.md).

## Build from source

**Requirements:** JDK 17, Android SDK Platform 36.1, Android Build Tools 36.0.0, Gradle 9.3.1 and an Android development environment with access to Google's Maven repository.

```bash
git clone https://github.com/pramod1731997/TextileTracker.git
cd TextileTracker
git checkout feat/vibrant-factory-experience

# The repository uses an installed Gradle command.
gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

**Local signing:** The Android debug build expects a `debug.keystore` at the repository root. For local-only development, create your own with `keytool` or configure your own signing setup. A locally signed APK will **not** be update-compatible with the shared, stably signed preview unless it uses that exact certificate. Do not commit keystores, passwords, `.env` files or secret values.

The CI workflow runs unit tests, builds the APK, verifies its package/signature/version and publishes an installable artifact **only** when the protected repository signing secret is available on a trusted push.

## Repository layout

```text
app/src/main/java/com/example/
├── MainActivity.kt        # Android entry point
├── data/                  # Room entities, DAOs, database and repository
└── ui/                    # Factory workspaces, forms, charts and navigation
    └── theme/             # Color, typography and visual tokens
app/src/test/              # Kotlin, Room and Compose-related regression tests
.github/workflows/         # Android build and test automation
docs/                      # Preview safety and release QA (development branch)
```

## Advanced editor polish (next review step)

The [`feat/vibrant-advanced-registers`](https://github.com/pramod1731997/TextileTracker/tree/feat/vibrant-advanced-registers) branch builds on the Vibrant Factory Experience without changing the database schema or existing production-save logic.

- **Full TAKA Register:** Readable record cards on narrow phones, five-column accounting table on wider displays, compact color-coded totals, and a smaller search-category dropdown with clearable filters. Tapping a record still opens its existing edit dialog.
- **Powerlooms & Cuts:** Slim operational counters, tighter list/grid controls, remembered filters, and search across loom number, unit, mounted beam number and fabric quality.
- **Integrity:** Changes are presentation/search only. Production dates, TAKA numbering, movement history, backups and Room transactions are unchanged.
- **Acceptance:** Requires green CI, an update-compatible signed preview APK, and Android visual testing before merging.

**Documentation policy:** Every subsequent UI implementation step updates this README on the working branch, and the main-branch README tracks its review status. A green build is not the same as device approval.

## Warping Hall and Factory Setup editor polish (next review step)

The [`feat/vibrant-beam-factory-editors`](https://github.com/pramod1731997/TextileTracker/tree/feat/vibrant-beam-factory-editors) branch builds on the responsive Advanced Registers preview. It is a **draft implementation under CI and on-device review**, not merged into `main`.

- **Warping Hall / New Beam:** Compact step labels and batch summary; prefix-aware numbering previews that show the same final numeric-group sequence as the backend; detects beam IDs already registered for the selected month; invalid/zero batches cannot silently save a single beam.
- **Safe creation:** Saving disables both actions until the asynchronous Room transaction completes. *Save & Add Next* advances the beam number and shows success only after a confirmed commit. Custom operator splits must be valid and add up to the configured rate.
- **Factory Setup editors:** Distinctly colored headings with actual saved-master counts, denser form spacing and clearer empty-state instructions. Existing machine, loom, beam-quality, hamal, gala, import and backup save actions remain unchanged.
- **Regression coverage:** Prefix-bearing IDs, batch limits, month-specific duplicate detection, saved-master counts and Compose header rendering.
- **Update contract:** Same preview application ID, same stable signing certificate and increasing Android versionCode; **never uninstall** an older installed preview merely to test the redesign.

The code is a visual and validation improvement, with **no Room schema change**. Device testing is still required before a final merge.

## Data handling and limitations

- **Offline-first:** Factory data is stored locally in Room. The app does not provide automatic multi-device synchronization.
- **Manual backups:** JSON export/restore is an operator-managed process. Save the backup somewhere other than app-private storage.
- **Recorded vs. live status:** `On loom`, `Stored` and `Completed` describe saved workflow states; they are not live sensor readings or guaranteed machine uptime.
- **Historical production:** Quick Entry can backdate a TAKA currently available on a mounted beam. Older unmounted beams require the relevant full-register or import workflow.
- **Preview quality:** Automated checks do not replace device tests of large registers, accessibility, real production data, backup/restore or long-term performance.

## Development progress

- **Phase 0–2:** Update-safe preview signing, compact navigation and configurable floor map.
- **Phase 3–4:** Linked Beam/Loom/TAKA details, Factory Setup and faster production entry.
- **Phase 5:** Backdated TAKAs, editable serial numbers and historical analytics.
- **Phase 6:** Accessibility, performance checks, large-dataset backup/restore tests and QA guidance.
- **Current visual work:** Compact Warping Hall and the colorful **Vibrant Factory Experience**.
- **Advanced editor polish:** Responsive Full TAKA Register and Powerlooms & Cuts workspaces (**under review**).
- **Warping Hall & Factory Setup forms:** Prefix-aware beam batch preview, duplicate protection and colorful editor summaries (**under review**).
- **Next improvements:** Richer action feedback, easier bulk operations, more complete editor UX and real-device release acceptance.

For on-device verification steps, see the [Phase 6 release checklist](https://github.com/pramod1731997/TextileTracker/blob/feat/vibrant-factory-experience/docs/PHASE6_RELEASE_QA.md).

---

**Maintained in:** [pramod1731997/TextileTracker](https://github.com/pramod1731997/TextileTracker) · **Development status:** Preview under active review; no production release or merge is implied by this README.
