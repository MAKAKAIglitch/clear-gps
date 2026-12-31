# BeaconDB marker on the map

## Decision
- Render only the most recent successful BeaconDB coordinate held by the current app session.
- Do not retain or draw a trail of previous BeaconDB estimates.
- Use a purple marker (#8B5CF6) with a white outline to distinguish it from the blue Android/GNSS marker, red local radio estimate, amber manual anchor, and green privacy zones.
- Render a translucent geodesic accuracy footprint from the accuracy value returned by BeaconDB.
- The marker and footprint share the existing BeaconDB map-layer visibility switch. Hiding the layer is presentation-only and does not issue a request.
- Clearing the current BeaconDB result removes both marker and accuracy footprint. The result is not persisted to the local radio database.

## Implementation
- Added a dedicated GeoJSON source for the accuracy footprint.
- Reused the map controller's geodesic accuracy polygon generation.
- Passed the response accuracy alongside the latest response coordinate.
- Added Russian and English strings plus English fallbacks for other supported locales.

## Interpretation
The circle represents the provider-reported horizontal uncertainty, not a guaranteed confidence boundary. It is not evidence that the estimate is correct. The purple marker remains visible only while a current successful result exists and the map layer is enabled.
