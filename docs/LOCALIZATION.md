# Localization architecture

Clear GPS ships English and Russian, and the per-app locale selector supports Finnish (`fi`), Lithuanian (`lt`), Latvian (`lv`), Romanian (`ro`), Ukrainian (`uk`), Belarusian (`be`), Polish (`pl`), Estonian (`et`) and Kazakh (`kk`). Moldova and Romania share the Romanian catalogue (`ro`). The implementation remains resource-driven; adding a language does not require language-specific UI or domain branches.

## Source of truth

- Android string resources are the only source of user-facing text.
- `app/src/main/res/values/strings.xml` is the canonical resource catalogue and English fallback.
- `app/src/main/res/values-ru/strings.xml` contains Russian translations.
- Add future languages as Android resource qualifiers (for example, `values-de/strings.xml`). Do not add language-specific branches to UI or domain code.
- Keep the existing Android per-app locale mechanism (`AppCompatDelegate.setApplicationLocales`) as the single language-selection path. Empty locale list means follow the system.

## Supported locales and translation status

- Locale tags are listed in `app/src/main/res/xml/locale_config.xml` and in the settings selector.
- The first translation pass covers the application entry points, navigation, settings/map labels, GNSS recording and satellite controls, risk-feedback actions, and vehicle-location labels.
- Each new locale mirrors the complete Android string catalogue (including the nine language-name resources) so resource keys and format signatures remain stable. Extended diagnostic, database, radio-refinement, OBD-II and some service messages still use English wording until their translations are reviewed. This is an initial rollout, not a claim of complete app-wide translation.
- Language names are endonyms (for example, `Suomi`, `Lietuvių`, `Română`) so users can identify them regardless of the currently selected app language.

## Resource naming

Use stable, semantic snake_case keys grouped by feature:

- `common_*`: shared actions and labels (`common_save`, `common_cancel`).
- `nav_*`: navigation.
- `map_*`, `settings_*`, `gnss_*`, `radio_*`, `obd_*`, `car_*`: feature-specific UI.
- `error_*`, `status_*`, `notification_*`: messages and background status.
- `a11y_*`: content descriptions and accessibility labels.

Keys describe meaning, not the current Russian or English wording. Once published, do not rename a key just because its wording changes.

## Compose and Android code

- Compose UI: use `stringResource(R.string.key)`; for formatted strings use `stringResource(R.string.key, value)`.
- Activities, services, workers, receivers and notifications: use `context.getString(R.string.key, ...)` or the appropriate Context.
- View content descriptions, notification titles/bodies, permission rationale, dialogs, toasts, exported-file UI and empty/error states must also use resources.
- Domain and core modules must not contain UI copy. Return typed error/state identifiers and map them to resources at the Android UI boundary.
- Never build sentences by concatenating translated fragments. Translate the complete sentence as one resource.
- Do not use a visible English or Russian string as a fallback in Kotlin. Missing translations should fall back through Android's default resource resolution.

## Parameters, plurals and formatting

- Use positional format arguments with explicit types, e.g. `%1$d`, `%2$s`; keep the same argument contract in every locale.
- Use `<plurals>` for counts (points, satellites, observations, files, requests). Do not manually append a translated plural suffix.
- Use Android locale-aware number/date/time formatting for user-visible values. Keep protocol values, identifiers, units mandated by external formats, and machine-readable exports unchanged.
- Escape XML characters correctly and use apostrophe/quote rules required by Android resources.
- Never put personal data, radio identifiers, coordinates, API keys or secrets into translation resources.

## Adding a language

1. Copy the complete default `strings.xml` resource catalogue into the new locale folder.
2. Translate values, preserving every resource name, format argument and plural quantity.
3. Add the language tag to `app/src/main/res/xml/locale_config.xml` so Android 13+ can expose it in system app-language settings.
4. Add a translated README/documentation section only when the user-facing project docs need it; app resources remain independent.
5. Run resource compilation, unit tests and the debug build. Check the language manually on a device/emulator, including long strings and RTL layout if adding an RTL language.

## Definition of done for the current RU/EN migration

- No user-visible hardcoded Russian/English copy remains in Kotlin UI, services, workers, receivers or notifications (technical identifiers and protocol strings are exempt).
- Every default resource key has a Russian counterpart, and all format arguments/plural definitions match.
- Dynamic content is formatted by locale; no sentence fragments are concatenated.
- Language selection survives process restart and follows system language when set to System default.
- All screens, dialogs, menus, accessibility descriptions, notification channels/messages and Android Auto surfaces are reviewed.
- Debug build and unit tests pass; both languages are visually checked on a narrow and a regular screen.

## Scope boundaries

Localization must not change positioning algorithms, sensor sampling, radio scanning, database schemas, exported machine-readable formats or network behavior. UI language is presentation state only.
