# BeaconDB diagnostic logging and CI localization fix — 31-12-2026

Branch: `dev`.
Scope: BeaconDB failure diagnostics and Android CI localization validation.
Privacy: implementation notes only; no personal coordinates, radio identifiers, device data, or diagnostic logs.

## CI failure

- Workflow run `52866773101` for commit `3448013b6d10c8525b6142d0234ea26b4320f4fa` failed in the `test-and-build` job.
- Failure occurred in `scripts/check-localization.py` before Gradle tests/build ran.
- Ten new `home_beacondb_*` resource keys existed in English and Russian, but were absent from nine fallback locale resource files: Belarusian, Estonian, Finnish, Kazakh, Lithuanian, Latvian, Polish, Romanian, and Ukrainian.
- Fix: add English fallback values for all ten keys to each of those locale files. Primary English and Russian translations remain unchanged.

## BeaconDB error diagnostics

- `BeaconDbClient` now writes diagnostic entries for invalid requests, request serialization failures, oversized payloads, non-2xx HTTP responses, invalid/coordinate-free responses, and network exceptions.
- Entries include only the failure stage, HTTP status, response character count, or exception class.
- Raw request/response bodies, coordinates, MAC/BSSID values, cell identifiers, and exception messages are not written.
- Logging uses the existing `DiagnosticLogStore`, so it respects the user's diagnostic-logging opt-in and existing retention/redaction rules.
- Cancellation is not logged as an error because it can be an expected lifecycle event.

## Validation

- The next Android CI run must confirm the localization checker, unit tests, and build all pass. This commit is not considered validated until that run completes successfully.
