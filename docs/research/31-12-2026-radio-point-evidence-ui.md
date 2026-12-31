# Radio point evidence card

## Existing data model
- A saved radio point stores the timestamp at which its current coordinate was assigned (position_observed_at).
- recordScan() writes the scan summary and every recorded signal observation using the same timestamp.
- Before this change, scan_history kept scan counts and an estimated match count, but did not retain the estimator's contributing provider list, matched radio types, conflict/ambiguity flags, or the coordinate reference provider.
- The detail sheet therefore could show one radio point's own history, but could not explain the complete scan that supplied its saved coordinate.

## Implementation
- Extended scan_history with the estimate fingerprint, fallback flag, matched radio types, contributing providers, coordinate reference source and accuracy, source-conflict flag, and ambiguous-fingerprint flag.
- Added additive SQLite migration from schema version 26 to 27; existing rows receive neutral defaults and are not rewritten.
- Added a lookup that joins the exact scan timestamp to its recorded radio observations, including signal strength, frequency, quality status, and source name.
- The map detail sheet now displays the coordinate reference and its accuracy separately from the radio estimate accuracy, contributing providers, radio types, match count, conflict/ambiguity/fallback warnings, and the individual signals recorded in that scan.
- The card clarifies that a radio observation marker represents where the handset received the signal, not necessarily the transmitter's installation location.
- Added smoothed RSSI and accuracy history charts using the selected radio point's retained observations.
- Added Russian and English text plus English fallback strings for the other supported locales.

## Data limitations
- The evidence panel uses the exact scan timestamp associated with the saved point coordinate. Selecting a historical observation switches the panel to that observation's scan snapshot. It does not substitute current live device state.
- Legacy, manually edited, imported, or otherwise unlinked coordinates may have no matching scan snapshot; the UI reports that instead of inventing provenance.
- Individual signal rows are available only when that scan was recorded. Scan summaries can exist without individual signal rows.
- The panel displays at most 256 individual signal records and 24 rows at once; the scan counts and match metadata remain complete for the saved summary.
- The charts show the selected radio point's own historical observations, not a reconstructed device movement track.
