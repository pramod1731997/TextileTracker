# Phase 0 — Release safety and preview installation

This project uses a separate preview application ID: `com.aistudio.textiletracker.txlmbt.businesspreview`. It does **not** share the existing production app's Room database.

## CI-verified code baseline

- Branch: `baseline/business-edition-2.1-ci-green`
- Commit: `e9fb0d9c727f6f3925850e91dfe0a41c0f87e806`
- Existing UI PR: #8 (`feat/business-edition-complete-ui` → `main`)
- Phase 0 work happens on its own branch and must not be merged to production without review.

## One-time setup: persistent preview signing key

The version 2.1 code baseline passed CI but still requires on-device acceptance testing. The CI workflow originally generated a new key for each run. Android considers APKs signed by different keys to be different upgrade identities even if their package IDs match. Do not distribute those temporary-key APKs as upgrades.

Generate and preserve a single **preview-only** keystore. A preview key was supplied separately for Phase 0; do not add it to Git, upload it to issues/PRs, or post its Base64 contents in chat.

- Filename: `TextileTracker-Preview-Signing.keystore`
- Alias: `androiddebugkey`
- Store/key password: `android` (**preview signing only**, not suitable as a production release key)
- Expected certificate SHA-256: `D8:C2:B1:53:C8:80:C2:99:C0:39:74:07:47:02:86:72:67:25:C2:16:69:80:FF:62:58:E8:00:06:31:7E:40:F7`

On a trusted Windows PC, copy the keystore to a secure offline backup location. With PowerShell:

```powershell
$path = "$env:USERPROFILE\Downloads\TextileTracker-Preview-Signing.keystore"
$encoded = [Convert]::ToBase64String([System.IO.File]::ReadAllBytes($path))
Set-Clipboard -Value $encoded
```

Open **Repository → Settings → Secrets and variables → Actions → New repository secret**.

Create **`BUSINESS_PREVIEW_KEYSTORE_BASE64`** and paste the clipboard's Base64 string. Clear the clipboard after saving. Do not store this string in repository files or GitHub Actions variables; it must be an encrypted secret.

The workflow reads this secret **only on a trusted `push` workflow run**, not pull requests. On a pull request or when the secret is absent, CI generates a temporary key only to compile and verify the APK; it does **not** publish the APK artifact. When the secret is present on a push, it builds, verifies the APK signature, reports the checksum and uploads `TextileTracker-BusinessEdition-StablySigned-APK`.

**Important:** Installing a preview from a previous CI run with its old temporary signing key cannot be upgraded in place to this newly signed preview. Export your data before uninstalling the earlier preview.

## Android data-protection checklist

1. Open the existing installed preview (or production app, whichever actually contains the factory records).
2. Go to **More → Factory Setup → Backup & restore** and export an offline JSON backup to a location you can find again.
3. Open the saved JSON file in a trusted text editor and verify it is not empty and contains keys such as `backup_format_version`, `beams`, `takas`, `beam_movements` and `taka_audit`. Do not modify the backup.
4. Keep another copy away from the phone before uninstalling *any* version. Uninstalling removes the app's local Room database. The production app and preview app have different app IDs and cannot share app-private data automatically.
5. After setting the signing secret, run a push CI build. Confirm the uploaded artifact name contains **StablySigned** and the signing certificate fingerprint matches this document.
6. If the old preview was signed with a different key, uninstall **only that preview package**, install the newly signed preview APK and use **Backup & restore → Restore** to import the preview's own validated JSON backup.
7. Confirm beam count, powerloom count, TAKA totals, movement history, audit records and saved prefixes before entering new production. Do not assume the restore succeeded solely because the screen opens.
8. Once the stable-signed preview is installed, later preview APKs can update it in place, provided the application ID and signing key stay the same and Android versionCode rules are satisfied.

## CI gates

- Compile and run `:app:testDebugUnitTest` and `:app:assembleDebug`.
- Set a monotonically increasing preview `versionCode` using `-PpreviewVersionCode=$GITHUB_RUN_NUMBER` without altering ordinary release builds.
- Confirm the APK is nonempty and cryptographically signed using `apksigner verify`.
- Compute the APK SHA-256 checksum.
- Publish **only** when the persistent signing secret was used.
- Preserve the same Room schema and explicit migrations; do not use destructive migration fallbacks.
- Run the backup snapshot, invalid-import, movement-history, audit-history and Room migration regression tests.

## Known limitations

- The app has an **offline JSON export/restore**, but it is not an automatic off-device backup. The operator must save a copy.
- The CI job can validate application code and a sample in-memory database. It cannot verify data already stored on a specific physical Android device; that requires an on-device export/restore rehearsal.
- The preview signing key is not a production signing identity. The release signing pipeline must remain separate.
- Installing the stable-signed preview over a previously ephemeral-signed preview is not supported without a data export, uninstall and restore.

## Stable-signing verification after adding the secret

After `BUSINESS_PREVIEW_KEYSTORE_BASE64` is saved, a **new trusted push build** must be run. A previously green build does not prove the secret was read. The new push workflow is expected to log `Using persistent preview signing key from Actions secrets`, validate the pinned certificate fingerprint, run Kotlin/Room tests, verify `apksigner`, and publish `TextileTracker-BusinessEdition-StablySigned-APK`. If the key is missing or incorrect, **do not install or distribute** the output as an update.
