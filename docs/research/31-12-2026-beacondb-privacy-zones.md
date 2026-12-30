# BeaconDB correction and privacy zones — 31-12-2026

Branch: `dev`.
Scope: BeaconDB radio positioning, privacy-zone behavior, and map presentation.
Privacy: this note contains only implementation details; no personal coordinates, radio identifiers, device data, or logs.

## Existing implementation

- `BeaconDbRequest` already supports one combined request containing cellular observations, Wi-Fi access points, and BLE beacon addresses.
- The serializer currently includes the BLE section in the request. Server-side use of BLE for coordinate resolution is not guaranteed and must be validated independently; the app must not claim BLE improves the returned coordinate until measured.
- BeaconDB results are held in a bounded in-memory cache and can enter radio fusion. Network requests are consent-gated and use a persistent cooldown.
- Existing automatic request limits: changed identity at least 2 minutes after the previous attempt; successful identical identity refresh after 15 minutes; failed identical identity retry after 5 minutes.

## Implemented behavior

- Added `ZonePurpose.SPOOF` and `ZonePurpose.PRIVACY` to saved zones. Old stored zones and old exports default to `SPOOF` for backward compatibility.
- Spoof-zone enforcement now considers only `SPOOF` zones. Privacy zones do not suppress local radio collection or local positioning.
- Added a fail-closed BeaconDB privacy policy: an enabled privacy zone blocks network lookup and cached BeaconDB estimates when the known position falls inside the polygon. If privacy zones exist but the current position is unknown or invalid, BeaconDB lookup is blocked.
- The policy is applied to live radio scans, automatic external-database refresh, and manual BeaconDB lookup. Live scans use the trusted physical position when available, otherwise the local radio estimate; an unknown position or uncertainty wider than 50 km fails closed; otherwise the uncertainty radius is included when testing polygon overlap.
- BeaconDB can now be queried even when a local estimate exists, subject to the existing cooldown. Its estimate is rejected if its uncertainty area intersects a configured spoofing zone. Otherwise it is admitted as a correction only when its reported accuracy is at least 15% better than the best local/RTT reference and the two uncertainty areas are spatially compatible. With no local reference, BeaconDB remains a fallback.
- Privacy zones have a separate green map overlay and a map-layer visibility setting that defaults to hidden. Creating a privacy zone enables its map layer so the newly created polygon is immediately visible.
- JSON/GeoJSON zone exports and settings-zone backups preserve zone purpose; legacy formats import as spoofing zones.

## Current public BeaconDB API and privacy notes (checked 31-12-2026)

- Official developer information describes `POST /v1/geolocate` as MLS/Ichnaea-compatible and labels BeaconDB experimental; coverage and estimates may be incomplete or unreliable.
- The current Clear GPS request body already sets `considerIp=false` and disables both `lacf` and `ipf` fallbacks. A BeaconDB answer therefore cannot silently fall back to IP-only or coarse cell positioning when radio matches are absent.
- The official privacy notice says submitted request-body identifiers (such as queried MAC addresses) and returned coordinates are not recorded in request logs. It does state that standard HTTP logs include the caller IP address, timestamp, URL, and User-Agent, retained for 28 days. Privacy zones prevent the request entirely; outside them, the service still sees normal network metadata.
- The public geolocation documentation does not clearly guarantee that BLE contributes to `/v1/geolocate`. An independent test published on 25-10-2025 found that BLE was accepted/stored but did not change location resolution at that time. Keep BLE in the combined request for forward compatibility, but treat it as unverified until a controlled live test proves it affects the returned coordinate.

## Important limitations and follow-up

- BeaconDB accuracy is provider-reported and may be optimistic. The spoof-zone rejection, 15% comparison, and spatial compatibility check are conservative admission heuristics, not an empirically calibrated accuracy guarantee.
- BeaconDB and local fingerprints may use the same physical radio identifiers. Their estimates are correlated and must not be interpreted as independent confirmations. Fusion weights remain conservative.
- BLE request serialization exists, but BeaconDB's actual use of BLE for geolocation requires service-side verification and device-level measurements.
- The current cooldown is identity-based and persists in preferences. Changed identities are limited to one attempt per 2 minutes, successful identical requests refresh after 15 minutes, and failed identical requests retry after 5 minutes. Manual lookups now share this cooldown and first reuse a valid in-memory cache entry.
- Validate polygon edge cases, antimeridian-crossing zones, and coarse location uncertainty. Unknown position intentionally blocks BeaconDB whenever privacy zones are enabled.

## Verification plan

- Unit tests: inside/outside privacy polygons, unknown position, disabled zones, correction improvement threshold, spatial inconsistency rejection, and no-local fallback.
- Integration tests: no BeaconDB request or cached BeaconDB fusion inside a privacy zone; local Wi-Fi/Cell/BLE positioning continues normally.
- UI tests/manual checks: privacy zones are green, hidden by default, visible after creation, and independently toggleable from the map layer menu.
- Network tests: one combined request for all available supported radio types, correct handling of HTTP 429, and cooldown persistence across service restarts.

