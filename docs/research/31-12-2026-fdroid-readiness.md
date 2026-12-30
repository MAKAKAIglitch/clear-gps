# F-Droid readiness audit — 31-12-2026

## Scope
Public-source review of Clear GPS readiness for submission to the official F-Droid repository. No personal data, device identifiers, coordinates, or private logs included.

## Repository snapshot
- Repository: https://github.com/MAKAKAIglitch/clear-gps
- Default branch: `dev`
- Repository created: 2026-10-24.
- Audit date: 2026-12-31; the project has not yet completed three months of public development.
- Android application ID: `org.cleargps`.
- Minimum SDK: 26; target SDK: 35; compile SDK: 36.
- Source LICENSE file contains the MIT License.
- GitHub's license detector currently reports `other` / `NOASSERTION`, despite the MIT text being present. Confirm SPDX/license detection and ensure all bundled assets/dependencies have compatible licenses.

## Confirmed F-Droid blocker
`app/build.gradle.kts` declares:
`com.google.android.gms:play-services-location:21.4.0`.

GitHub code search locates usage in `app/src/main/java/org/cleargps/MockLocationOutput.kt`, including `FusedLocationProviderClient`, `LocationServices`, and `GoogleApiAvailability`.

F-Droid's official Inclusion Policy excludes proprietary dependencies such as Google Play Services from the main repository. This is a concrete blocker for the current build. Investigate replacing the fused provider with Android platform location APIs (e.g. LocationManager) or implementing a genuinely separate F-Droid-compatible product flavor that has no proprietary GMS dependency. Do not remove the dependency until behavior, mock-location output, Android versions, and devices without GMS are tested.

## Policy and timing
- F-Droid requires FLOSS licensing for the application and its dependencies, and builds from public source.
- The Inclusion Policy says apps should have at least three months of active public development unless there is evidence of users or another stated exception. Repository creation date is 2026-10-24; three months elapse on 2027-01-24.
- Reproducible builds are best practice, not an absolute inclusion requirement. Establish a stable developer signing key and investigate reproducibility early because switching signing keys later can force users to reinstall.
- All runtime and build dependencies, plugins, assets, fonts, and any network services need a license/compliance review.
- Confirm that no proprietary analytics/tracking or advertising SDKs are included.
- Confirm app ID uniqueness, release tags, versionCode progression, command-line build steps, and no build-time downloads of untracked binaries.
- Current `app/build.gradle.kts` also declares MapLibre, OkHttp, AndroidX, WorkManager, AndroidX Car App, LeakCanary (debug-only), JUnit and Robolectric. Each must be checked at the exact resolved version, including transitive dependencies and build plugins. Do not assume a dependency is accepted merely because its source is public or it is hosted on Maven Central.

## Current assessment
The project is a plausible F-Droid candidate, but it is not ready for submission today. The GMS dependency is the immediate technical blocker. The public-development age is an additional timing concern; based on the repository creation date, the three-month mark is 2027-01-24 unless the project can demonstrate the policy exception.

## Recommended sequence
1. Keep the current release stable while auditing the full dependency graph and assets.
2. Decide whether to remove GMS entirely or create and test a separate F-Droid-compatible build flavor.
3. Preserve core functionality without Google Play Services; verify mock-location behavior on devices with and without GMS.
4. Add a reproducible command-line build path and pin all dependencies/toolchains.
5. Verify the MIT license and SPDX metadata, plus licenses for icons, fonts, map assets, and other resources.
6. Build and test a release APK from a clean checkout; check versionCode, signing, permissions, and behavior.
7. Once eligibility/timing is satisfied, prepare F-Droid metadata and submit a merge request to fdroiddata.
8. If the official repository is not yet possible, consider an independently hosted F-Droid-compatible binary repository only after signing, update, and trust implications are understood.

## Official references
- Inclusion Policy: https://f-droid.org/docs/Inclusion_Policy/
- Submission Quick Start: https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/
- Build Metadata Reference: https://f-droid.org/docs/Build_Metadata_Reference/
- Developer FAQ: https://f-droid.org/docs/FAQ_-_App_Developers/
- Anti-Features: https://f-droid.org/docs/Anti-Features/
- Clear GPS repository: https://github.com/MAKAKAIglitch/clear-gps


## Implementation follow-up — 31-12-2026

The GMS location dependency is removed on the `remove-gms-location-provider` branch:
- Remove `com.google.android.gms:play-services-location` and all `FusedLocationProviderClient` / Google Play Services calls.
- Retain Android `LocationManager` test providers, including the system `fused` provider on API 31+.
- Keep physical GPS and network inputs untouched in GPS/Auto modes.
- On Android 8–11, the system `fused` test provider is not used by the current policy. In GPS/Auto modes, where replacing the physical GPS and network inputs is deliberately avoided, mock output may therefore be unavailable without Google FLP. Radio-only mode continues to use the configured system GPS/network test providers.
- The Google FLP-specific status panel was removed; the system fused provider's active flag remains internal to service recovery/cleanup.
- New status messages are localized in English and Russian. Existing preference storage keys retain their underlying values to avoid breaking upgrades.

Device validation is still required, especially Android 8–11 and Android 12+ with the selected mock-location app. This source change alone does not establish F-Droid acceptance; the full resolved dependency and license audit remains necessary.
