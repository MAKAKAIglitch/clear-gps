# README GitHub badges research

Date: 2026-12-29

## Scope

This note documents the live indicators added to the README on the `dev` branch:
- repository stars;
- total downloads of assets attached to GitHub Releases;
- status of the Android CI workflow on `dev`.

No personal or private information is included.

## Implementation

Repository: https://github.com/MAKAKAIglitch/clear-gps

### Stars

`https://img.shields.io/github/stars/MAKAKAIglitch/clear-gps?style=for-the-badge&logo=github`

The badge displays the public repository star count and links to the stargazers page.

### Downloads

`https://img.shields.io/github/downloads/MAKAKAIglitch/clear-gps/total?style=for-the-badge&logo=github`

This metric counts downloads of assets attached to GitHub Releases. It does not count GitHub Actions workflow artifacts. The README calls out this distinction.

### Build and tests

`https://img.shields.io/github/actions/workflow/status/MAKAKAIglitch/clear-gps/android.yml?branch=dev&label=Build%20%26%20tests&style=for-the-badge&logo=githubactions`

Workflow file: `.github/workflows/android.yml`

The `dev` branch workflow is named `Android CI`, runs unit tests and builds the debug APK. It also uploads test reports on failure and the APK as an Actions artifact. The badge reports the workflow status for `dev`, not device-level validation.

## Verification notes

- Confirmed the repository contains the `dev` branch.
- Confirmed the workflow filename is `android.yml` on `dev`.
- Confirmed the workflow runs on push, pull request and manual dispatch.
- Confirmed the workflow uploads the debug APK as a GitHub Actions artifact.
- A separate research file was used because `docs/research/29-12-2026.md` already exists on `dev`.
- Badge values are dynamic; no counts are hardcoded.

## Public references

- Shields.io: https://shields.io/
- GitHub workflow status badge documentation: https://docs.github.com/actions/monitoring-and-troubleshooting-workflows/adding-a-workflow-status-badge
- GitHub Actions artifacts: https://docs.github.com/rest/actions/artifacts
- GitHub Releases: https://docs.github.com/rest/releases

## Maintenance

If the workflow file is renamed, update the workflow badge URL. If APKs are attached to GitHub Releases, the downloads badge will count those release assets automatically.
