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
| Review | [PR #17 — Vibrant Factory Experience](https://github.com/pramod1731997/TextileTracker/pull/17) | Draft, not merged. |
| **Next design step (review)** | [PR #18 — Advanced register polish](https://github.com/pramod1731997/TextileTracker/pull/18) | CI verified; stably signed preview **154** available from [run #44541903961](https://github.com/pramod1731997/TextileTracker/actions/runs/44541903961). Not yet device-approved or merged. |
| **Next form refinement (draft)** | [PR #19 — Warping Hall + Factory Setup](https://github.com/pramod1731997/TextileTracker/pull/19) | Automated checks passed; [stable-signed update v158](https://github.com/pramod1731997/TextileTracker/actions/runs/44546688327) verified. On-device acceptance and merge still pending. |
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

## Advanced editor polish — in review

The next design step is tracked in [draft PR #18](https://github.com/pramod1731997/TextileTracker/pull/18) and its [feature-branch README](https://github.com/pramod1731997/TextileTracker/blob/feat/vibrant-advanced-registers/README.md).

- **Full TAKA Register:** Readable mobile TAKA cards, wide-screen accounting table, slim vibrant totals and compact search-category filters.
- **Powerlooms & Cuts:** Compact mounted/available statistics, tighter list/grid navigation and broader loom/beam/quality search.
- **Status:** Advanced register source and CI are verified: [trusted build #44541903961](https://github.com/pramod1731997/TextileTracker/actions/runs/44541903961), preview versionCode **154**; the APK is signed with the existing preview certificate and its checksum has been checked. Physical-device testing and merge approval are still pending. The default branch continues to contain the earlier baseline.
- **Safety:** Room schema, factory records and signing identity remain unchanged in this design step.

Each subsequent implementation step will update the development README and the default-branch project overview. Final device testing and explicit merge approval remain required.

## Warping Hall creation and Factory Setup — next visual step

The newest draft step is [PR #19 — Warping Hall & Factory Setup forms](https://github.com/pramod1731997/TextileTracker/pull/19). It builds on the responsive Advanced Register branch and is **not merged into `main`**.

- **New Beam workflow:** Clear machine/quality/date/batch/number steps, prefix-aware batch preview, validation of machine range and month-specific duplicate IDs, one active save at a time and confirmed success feedback.
- **Operator splitting:** Wage shares must be finite, nonnegative and total the beam's configured rate before submission.
- **Factory Setup:** Colored compact editor headers with real counts for machines, looms, qualities, workers and gala rates, tighter spacing and more useful empty states.
- **Compatibility:** No Room schema, application package or preview-signing changes. [Trusted build #44546688327](https://github.com/pramod1731997/TextileTracker/actions/runs/44546688327) and [PR tests #44546800254](https://github.com/pramod1731997/TextileTracker/actions/runs/44546800254) both passed. Update-safe preview **versionCode 158** retains the existing certificate and package. APK SHA-256: `d484b0ba0eb312a29a9020e2b86d3af09a102f888c7c83b864c5a7df70208879`. Physical-device testing remains necessary.

The [feature-branch README](https://github.com/pramod1731997/TextileTracker/blob/feat/vibrant-beam-factory-editors/README.md) is updated in the same implementation step. Future changes continue to update documentation alongside code.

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
- **Advanced editor polish:** Responsive Full TAKA Register and Powerlooms & Cuts (**draft PR #18; not merged**).
- **Warping Hall and Factory Setup refinement:** Batch-preview safeguards, save feedback and compact colored editors (**draft PR #19; not merged**).
- **Next improvements:** More intuitive bulk actions, clearer edit/delete confirmations, richer action feedback and final device release acceptance.

For on-device verification steps, see the [Phase 6 release checklist](https://github.com/pramod1731997/TextileTracker/blob/feat/vibrant-factory-experience/docs/PHASE6_RELEASE_QA.md).

---

**Maintained in:** [pramod1731997/TextileTracker](https://github.com/pramod1731997/TextileTracker) · **Development status:** Preview under active review; no production release or merge is implied by this README.
