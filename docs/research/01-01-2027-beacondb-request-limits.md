# BeaconDB request limits and client-side pacing — 01-01-2027

## Summary

The official BeaconDB public documentation does not publish a numeric request quota (requests/second, requests/minute, daily quota, or per-client burst limit) for the public `POST https://api.beacondb.net/v1/geolocate` endpoint. Do not present an assumed number as a provider guarantee.

Official usage documentation:
- Identifies `/v1/geolocate` as MLS/Ichnaea-compatible.
- Asks clients to send a User-Agent identifying the application.
- Describes BeaconDB as experimental and potentially inaccurate/unreliable.
- Does not state a public rate quota or a documented retry schedule.
- Links to a Codeberg issue/comment for software integrators; the Codeberg issue tracker was not readable in this research environment.

Sources:
- https://beacondb.net/ (usage and developer sections)
- https://github.com/beacondb/beacondb (read-only source mirror)
- https://github.com/beacondb/beacondb/blob/main/src/main.rs
- https://github.com/beacondb/beacondb/blob/main/config.example.toml
- https://github.com/beacondb/beacondb/issues/11 (mirror says issue tracker moved to Codeberg)

## Server-source inspection

The public GitHub mirror currently reports 169 stars and 6 forks (checked 2027-01-01). It is explicitly a read-only mirror; Codeberg is the canonical project host.

Inspected `src/main.rs` and `config.example.toml` from the mirror:
- The Actix Web application registers the geolocate and geosubmit services.
- The shown application setup does not register a request-rate middleware or an application-level per-client request quota.
- The example server config exposes HTTP port, H3 resolution, GeoIP path and stats path; no rate-limit setting is shown.
- This is not proof that the public deployment has no limits: a reverse proxy, hosting layer, abuse protection, or operational policy may impose limits outside the source application. The public deployment's actual enforcement remains undisclosed.

## Clear GPS current implementation audit

At branch `dev`, HEAD inspected during this research:
- `BeaconDbClient` sends POST requests to `/v1/geolocate` and includes `User-Agent: ClearGPS/0.4.0 (+https://github.com/MAKAKAIglitch/clear-gps)`.
- Connect timeout: 8 seconds; read timeout: 12 seconds.
- Request body cap: 64 KiB; response read cap: 16,384 characters.
- Successful requests are cached in process memory for 120 seconds, maximum 32 entries.
- Live positioning uses `lookupCached`, so periodic radio fixes do not independently generate a network request on every scan.
- Explicit `lookup` performs a network request on cache miss.
- HTTP 429 is recognized and surfaced to the user, but the inspected path does not parse `Retry-After` or maintain a global cooldown after 429.
- Cache is process-local, not persisted in SQLite; disabling the source clears it.

## Recommended client policy (our own conservative guardrail, NOT a BeaconDB-published quota)

Until the provider confirms a policy, keep BeaconDB requests deliberately sparse:
1. One request in flight globally per app process; coalesce duplicate lookups.
2. Global minimum interval of 30 seconds between actual network requests (maximum 2/minute per running app instance), including changed fingerprints. Cache hits do not count as requests.
3. Preserve the existing 120-second successful fingerprint cache.
4. On HTTP 429, stop automatic requests and honor a valid `Retry-After` header. If absent or invalid, use exponential cooldown starting at 60 seconds, then 5 minutes, then 15 minutes; reset only after a successful request or a sufficiently long quiet period.
5. On 5xx/network errors, use bounded exponential backoff; do not retry immediately in a loop.
6. Keep lookups user/source-triggered or tied to a meaningful new radio snapshot, not every GPS tick. Never send duplicate Wi-Fi/cell/BLE lookups separately when one combined request can represent the same scan.
7. Keep the descriptive User-Agent and do not send submission requests; Clear GPS is lookup-only.

The 30-second global interval is an application safety budget, not a claim about BeaconDB's actual quota. It should be revisited if the maintainer publishes a quota or provides guidance.

## Privacy and validation

- No user coordinates, radio identifiers, device identifiers, or diagnostic logs are included in this note.
- Before implementation, add unit tests for global cooldown, cache bypass, concurrent request coalescing, 429 with and without Retry-After, and 5xx backoff.
