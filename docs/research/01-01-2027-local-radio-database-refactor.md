# LocalRadioDatabase decomposition — 01-01-2027

## Scope

Refactoring started from the current `dev` branch head `1fc369f6c3eacd933c3b502bc7cfda493a26d4c5`. This note records architecture only; no user coordinates, radio identifiers, device details, or private logs are included.

## First extraction

Moved the top-level radio/database data contracts out of `LocalRadioDatabase.kt` into `RadioDatabaseModels.kt` without changing package names, type names, properties, defaults, or constructor order. This keeps Kotlin call sites source-compatible and gives later storage components a dedicated home for shared records.

The extracted contracts cover radio signals and estimates, scan evidence/history, point and observation records, source/day/segment records, cell-site records, OSM queue records, BeaconDB refinement records, and import results.

## Safety constraints for subsequent stages

- Keep one `SQLiteOpenHelper` and one schema owner; do not create parallel helpers for the same database.
- Preserve database version, SQL statements, indices, migration order, transaction boundaries, and cursor mapping semantics.
- Extract cohesive persistence domains behind collaborators that receive the existing `SQLiteDatabase`/helper; avoid copying database ownership.
- Preserve public `LocalRadioDatabase` APIs as delegating facades until call sites are migrated.
- Run unit tests, localization checks, debug build, and minified release build after each logical extraction.
- Prioritize import/export and OSM cell-site queue only after mapping their dependencies and transaction boundaries.

## Validation

This extraction is structural. CI must verify compilation and existing tests before further decomposition. It does not claim performance or behavioral improvements.
