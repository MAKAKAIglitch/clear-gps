# BeaconDB request limits and Clear GPS client guardrails — 01-01-2027

## Provider-side findings

The official BeaconDB public documentation does not publish a numeric request quota (requests/second, requests/minute, daily quota, or per-client burst limit) for the public POST https://api.beacondb.net/v1/geolocate endpoint. Do not present an assumed number as a provider guarantee.

Official usage documentation:
- Identifies /v1/geolocate as MLS/Ichnaea-compatible.
- Asks clients to send a User-Agent identifying the application.
- Describes BeaconDB as experimental and potentially inaccurate/unreliable.
- Does not state a public rate quota or a documented retry schedule.
- Links to a Codeberg issue/comment for software integrators; the Codeberg issue tracker was not readable in the research environment.

Sources:
- https://beacondb.net/
- https://github.com/beacondb/beacondb (read-only mirror; canonical project host is Codeberg)
- https://github.com/beacondb/beacondb/blob/main/src/main.rs
- https://github.com/beacondb/beacondb/blob/main/src/geolocate.rs
- https://github.com/beacondb/beacondb/blob/main/config.example.toml
- https://github.com/beacondb/beacondb/issues/11

The public GitHub mirror reported 169 stars and 6 forks when checked on 2027-01-01. The inspected Actix application setup did not show an application-level rate-limit middleware or per-client quota, and the example configuration did not expose a rate-limit setting. The current geolocate handler defines MAX_GEOLOCATE_AP = 250 and truncates Wi-Fi AP input to that count. It does not impose an explicit cell-tower count cap in the handler. The server JSON parser is configured with a 500 MiB body limit. This does not establish that the public deployment has no additional limits: a reverse proxy, hosting layer, abuse-protection system, or operational policy may impose limits outside the source application.

## Clear GPS policy implemented

The following values are Clear GPS safety limits, not BeaconDB-published quotas:

- **Global hard ceiling:** 4 actual HTTP lookups in any rolling 60-second window, shared by automatic positioning, correction/fallback, and manual refinement.
- **Minimum spacing:** 15 seconds between actual requests.
- **Concurrency:** one request in flight per app process. Concurrent identical lookups wait for the first lookup and reuse its successful cache result.
- **Persistent pacing state:** request timestamps, cooldown deadlines, and failure counters are stored in SharedPreferences. No radio identifiers, coordinates, or request bodies are stored there.
- **HTTP 429:** honor a valid Retry-After value in either delay-seconds or HTTP-date format. If absent or invalid, use escalating pauses of 1 minute, 5 minutes, then 15 minutes.
- **HTTP 5xx and network failures:** bounded escalating pauses of 1 minute, 5 minutes, then 15 minutes. A successful response resets the transient-failure and 429 fallback streaks.
- **Automatic live correction:** a changed radio-identity fingerprint may be queried after 15 seconds; the same successful identity refreshes after 15 minutes; the same failed identity retries after 5 minutes. Snapshot capture for this path is no more frequent than every 15 seconds.
- **Historical database refinement:** retains its separate conservative 5-minute global interval and per-identity backoff (7 days after a saved success; 5 minutes, 30 minutes, then 12 hours after repeated failures). A rate-limited identity is eligible again after 1 minute, while the shared request throttle continues to honor any longer provider cooldown.
- **Manual refinement:** its user-selected interval remains 1–15 minutes, with a 1-minute minimum; no more than 10 candidate groups are processed per run, and the shared 4/minute ceiling still applies.
- **Successful result cache:** 120 seconds, at most 32 entries, process-local. Cache hits do not consume network request slots.
- **Transport bounds:** 8-second connect timeout, 12-second read timeout, request body maximum 64 KiB, response read maximum 16,384 characters.
- **Payload bounds:** at most 16 supported cells and 64 Wi-Fi access points per request; historical auto-refinement selects at most 32 Wi-Fi access points. BLE addresses are not sent.
- The descriptive User-Agent remains configured. Clear GPS calls only the read-only geolocate endpoint and does not submit observations.

## BeaconDB server request contract inspection

The current BeaconDB source mirror defines its geolocate request with `cellTowers`, `wifiAccessPoints`, `considerIp`, and fallback options. It does not define `bluetoothBeacons`; the current handler therefore does not process BLE input. The broader Ichnaea documentation describes a Bluetooth extension, but that field is absent from the BeaconDB fork inspected on 2027-01-01. Clear GPS now excludes BLE MAC addresses from the request body and from cache/identity fingerprints. BLE-only snapshots cannot trigger a BeaconDB request. The UI reports how many BLE beacons were detected but not sent.

The handler truncates Wi-Fi access points at 250, while Clear GPS caps them at 64. No explicit cell tower array cap was found in the handler; Clear GPS caps cells at 16. The Actix JSON body parser allows up to 500 MiB, while Clear GPS keeps its own 64 KiB payload ceiling. The handler attempts Wi-Fi geolocation first and returns it when available; only if Wi-Fi lookup fails does it iterate cell towers. It therefore does not jointly fuse Wi-Fi and cell measurements into one weighted estimate. The handler source does not expose a numeric per-client request quota.

## Existing privacy and request contract

- One request can contain supported GSM/WCDMA/LTE cells and Wi-Fi BSSID/RSSI. BLE MAC addresses are not serialized because the current BeaconDB handler does not support them.
- SSIDs, BLE MAC addresses, Bluetooth names and advertisement payloads, GPS coordinates, and scan history are not serialized.
- IP-only and coarse-cell fallbacks remain disabled in the request body.
- Network access remains opt-in and is blocked by configured BeaconDB privacy zones.
- The request cache is memory-only; raw identifiers are not written to the pacing preferences.

## Validation still required

Unit tests cover the rolling-window ceiling, minimum spacing, Retry-After seconds and HTTP-date parsing, persistent cooldown, escalating fallback pauses, transient failure backoff, and reset after success. Android CI and a controlled device/network check are still required to confirm compilation, integration behavior, and actual service responses. The configured 4/minute ceiling must be revisited if BeaconDB maintainers publish a quota or provide client guidance.
