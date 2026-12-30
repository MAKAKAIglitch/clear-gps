# Clear GPS discoverability and distribution research — 31-12-2026

## Scope

Public repository metadata, current README and releases were checked to identify practical improvements for user discovery and Android distribution. No personal user data, device identifiers, coordinates, or private logs were used.

## Repository snapshot

Repository: https://github.com/MAKAKAIglitch/clear-gps
Branch: `dev`

- Public Kotlin Android repository; default branch is `dev`.
- GitHub repository metadata reports 1 star, 0 forks and no topics at the time of inspection.
- Repository description is already meaningful: "Experimental Android app for locating a device without GPS using Wi-Fi, cellular and Bluetooth LE signals".
- Latest inspected release: `v0.4.0-beta`, published 2026-12-30.
- The release contains `Clear.GPS.v0.4.0-beta.apk`, size 77,514,047 bytes; GitHub reported 1 download at inspection.
- README includes Russian and English descriptions, feature summary, limitations, and MIT license reference.
- LICENSE contains the MIT License. GitHub repository API metadata reported license `other` / `NOASSERTION`; check GitHub license detection separately rather than assuming the license file is missing.
- README's installation section still points users to GitHub Actions for a Debug APK, while a tagged Release with an APK already exists. This creates a mismatch in the primary download path.

## Findings and recommendations

### 1. Fix the primary download path

Put a prominent "Download latest beta" link near the top of README pointing to:
https://github.com/MAKAKAIglitch/clear-gps/releases/latest

Explain that users should download the APK asset from the latest tagged release, not a workflow Debug artifact. State the Android minimum version and that the current build is beta/experimental. Keep build-from-source instructions in a separate section.

Each release should contain:
- Installable, developer-signed release APK (not a debug/test APK).
- Short RU and EN release notes.
- SHA-256 checksum published alongside the APK or in release notes.
- Clear version, beta/stable status, supported Android version, and known limitations.

### 2. Add GitHub topics and improve repository metadata

The repository currently has no topics. Suggested relevant topics (choose only those that accurately describe the project):
`android`, `kotlin`, `android-app`, `gps`, `gnss`, `geolocation`, `wifi`, `bluetooth-le`, `cellular-networks`, `radio-frequency`, `location-services`, `open-source`.

GitHub's documentation says topics help users discover repositories by subject and related topics. Keep the repository description concise and aligned with the actual capabilities. Add a social preview image showing the app and its core use case.

### 3. Make the README convert visitors into users

Recommended order:
1. One-sentence value proposition and beta status.
2. Screenshot strip / short demonstration showing the actual app.
3. Main download link to Releases.
4. Three or four concrete use cases and core features.
5. Honest accuracy, Android mock-location and privacy limitations.
6. Setup guide for users (including enabling Android mock-location provider if required).
7. Build instructions and contribution links.

Keep both Russian and English descriptions. Use searchable terms naturally: Android GPS alternative, GPS-denied positioning, Wi-Fi positioning, cellular positioning, BLE positioning, GNSS diagnostics, mock location. Avoid claiming guaranteed accuracy or replacement for emergency/navigation-grade positioning.

### 4. Prepare store metadata

Create Fastlane-compatible metadata under `fastlane/metadata/android/` (at minimum `en-US`, and optionally `ru-RU`), including short/full descriptions, icon, phone screenshots and changelogs. This is useful even before store submission and is specifically requested by IzzyOnDroid's inclusion policy.

### 5. Evaluate Android catalogs realistically

- IzzyOnDroid: potentially relevant for an open-source Android app, but current release APK is about 77.5 MB, exceeding its usual 30 MB per-app guideline. Its policy also requires a developer-signed release APK, suitable metadata and acceptable dependencies/behavior. Investigate APK size and dependency/license compliance before submitting.
- F-Droid: possible longer-term channel only after auditing all runtime/build dependencies for FOSS compatibility, confirming command-line reproducible buildability, and preparing metadata. MIT source license alone does not guarantee acceptance.
- Google Play: a separate option with account, policy and release-management requirements; decide later if the project wants a conventional store channel.

### 6. Reach the right audience

Prioritize communities that care about Android location, GNSS, radio surveying, wardriving, Wi-Fi/BLE and open-source mapping. Publish a concise, honest demonstration with screenshots/video, a direct Releases link, device/Android version, and what is experimental. Ask for feedback and reproducible bug reports rather than generic promotion. Do not spam unrelated communities or promise precision the app cannot guarantee.

Potential content:
- Demonstration: positioning in Radio-only mode and comparison with GPS availability.
- Technical post: how Wi-Fi/cellular/BLE observations contribute to a location estimate.
- Development update: GNSS diagnostics, radio database and map improvements.
- User guide: how to install the beta and configure Android mock location.

## Suggested priority

1. README: prominent latest-release APK link and corrected installation guidance.
2. Add accurate GitHub topics, social preview and concise description.
3. Add screenshots and a short demonstration.
4. Standardize release assets, signing, SHA-256 and bilingual notes.
5. Add Fastlane metadata.
6. Audit dependencies/APK size and then evaluate IzzyOnDroid/F-Droid.
7. Share focused demos in relevant communities and track traffic/downloads.

## Public references

- GitHub repository: https://github.com/MAKAKAIglitch/clear-gps
- Latest release: https://github.com/MAKAKAIglitch/clear-gps/releases/latest
- GitHub topics documentation: https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/classifying-your-repository-with-topics
- GitHub README documentation: https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/about-readmes
- IzzyOnDroid inclusion policy: https://izzyondroid.org/docs/general/AppInclusionPolicy/
- IzzyOnDroid FAQ: https://izzyondroid.org/faq/
- F-Droid submission quick start: https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/
