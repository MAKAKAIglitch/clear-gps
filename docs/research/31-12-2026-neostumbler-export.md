# NeoStumbler ZIP export

Date: 31-12-2026

## Implemented

Clear GPS exports a native NeoStumbler-compatible ZIP containing `wifis.csv`, `cells.csv` and `beacons.csv`. The exporter streams database cursors into ZIP entries rather than materializing the full export in memory.

- Every historical `radio_observations` row is exported.
- Legacy `radio_points` without observation history receive one representative row.
- Coordinates and accuracy remain blank when an observation has no valid coordinate pair.
- Cell identifiers are decoded only from canonical RAT/PLMN/area/CID keys; unsupported or incomplete identities are omitted rather than fabricated.
- Wi-Fi SSID, frequency, RSSI, coordinates, accuracy and timestamps are preserved.
- BLE MAC, RSSI, coordinates, accuracy and timestamps are preserved.

## Format limitations

The current Clear GPS observation schema does not retain all NeoStumbler-specific BLE beacon payload fields, cell PSC/ASU/ARFCN metadata, or per-observation scan-age values. Those columns are emitted empty or with zero age; BLE beacon type is `unknown`. The exporter does not invent these values.

A round-trip test imports a ZIP containing Wi-Fi, cellular and BLE records, exports it, checks the three CSV entries and reimports the archive while verifying observation counts and canonical cellular identity.
