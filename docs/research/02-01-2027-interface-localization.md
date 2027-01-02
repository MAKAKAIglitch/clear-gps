# Interface localization pass — 02-01-2027

Moved hardcoded interface copy into Android resources and added Russian and English translations for the main screen export/import feedback, map actions, observation deletion and radio-only explanation; export/crash dialogs; database and physical cell-site reference cards; algorithm recording and self-diagnostics in Settings; and map manual-placement accessibility labels.

Other existing locale folders intentionally fall back to the English default for new ui_* and a11y_* keys until those languages are translated separately.

No positioning, scanning, database schema, network, export-format or permission behavior was intentionally changed. Dynamic values use positional Android format arguments. Technical identifiers and protocol labels remain unchanged.

This is a focused pass, not a claim that every service status and diagnostic string in the application has been reviewed. The remaining less-common paths need a follow-up sweep. Run localization validation, unit tests and the debug build in GitHub Actions.
