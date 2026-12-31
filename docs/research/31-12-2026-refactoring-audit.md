# Рефакторинг Kotlin-кода Clear GPS — 31-12-2026

## Область проверки

Ветка: dev
Снимок: 3448013b6d10c8525b6142d0234ea26b4320f4fa
Метод: статический обзор структуры исходников и объявлений Kotlin. Поведенческие тесты и профилирование в рамках этого обзора не запускались. Пользовательские данные не использовались.

## Приоритетные кандидаты

### P0 — LocalRadioDatabase.kt (~439 KB, 8 651 строка)

Файл совмещает SQLite schema, создание таблиц и миграции; CRUD радионаблюдений и источников; оценку радиопозиции и fingerprint lookup; BeaconDB/OpenCellID refinement; сотовые площадки, сектора и OSM lookup queue; retention, удаление и undo; импорт/экспорт CSV, ZIP и SQLite; подготовку данных для карты.

Это наиболее сильный кандидат на декомпозицию. Рекомендуемая последовательность:
1. Вынести чистые алгоритмы позиционирования и геометрии в отдельные Kotlin-файлы без Android/SQLite-зависимостей.
2. Вынести импорт/экспорт и парсинг форматов в RadioDatabaseImportExport.
3. Вынести OSM cell-site queue и CRUD сотовых площадок в отдельный компонент.
4. Вынести источники, сегменты, trust weight, deletion undo и refinement в отдельные компоненты хранения.
5. Оставить в LocalRadioDatabase управление SQLite, транзакциями, миграциями и тонкую совместимость API.

Важно: не создавать несколько независимых SQLiteOpenHelper для одной базы. Новые компоненты должны получать общий helper/SQLiteDatabase или узкие DAO-интерфейсы. Сначала сохранить SQL и транзакционные границы, затем менять архитектуру.

### P0 — ClearGpsApp.kt (~287 KB, 4 893 строки)

Корневой Compose-метод ClearGpsApp содержит состояние приложения, навигацию, сканирование, запуск мониторинга, управление позиционированием, API lookups/refinement, OBD2-подключения, обновление карты и обработчики UI.

Предлагаемое разделение:
- AppNavigationCoordinator — переходы, выбранные вкладки и открытие деталей.
- RadioScanCoordinator — запуск сканирования, ожидание результатов и обновление локальных данных.
- PositionModeCoordinator — выбор режима, запуск мониторинга и переключение fallback.
- RadioRefinementActions — запуск/остановка уточнения и обработка событий.
- ObdConnectionCoordinator — поиск адаптеров, подключение и reconnect.
- Отдельные Compose-экраны/секции для независимых областей состояния.

Не переносить всё состояние в один ViewModel автоматически: сначала определить владельца каждого состояния и его жизненный цикл. Корневой composable должен постепенно стать сборщиком зависимостей и экранов. Проверять размер генерируемых Compose-методов — ранее в проекте уже встречался Kotlin backend MethodTooLargeException из-за разрастания корневого Compose-метода.

### P1 — LocationMonitorService.kt (~179 KB, 3 265 строк)

Сервис одновременно управляет Android lifecycle, GNSS callbacks, heartbeat, радио-сканированием, GPS acquisition watchdog, радио-fusion, автоматическим fallback, mock output, OBD2 fallback, инерциальной навигацией, диагностикой и уведомлениями.

Рекомендуемые извлекаемые компоненты:
- GnssDiagnosticsController — регистрация/снятие callbacks и сбор диагностики GNSS.
- RadioMonitoringLoop — циклы радио-сканирования и fusion.
- AutoPositionModeController — состояния GPS probe и radio fallback.
- MockLocationPublisher — публикация mock location и freshness watchdog.
- ServiceNotificationFactory — построение уведомления и статуса.

Сам Android Service должен остаться владельцем lifecycle и координировать компоненты. Не переносить Android callbacks в произвольные singleton-объекты. Сохранить порядок start/stop, отмену корутин и освобождение ресурсов.

### P1 — RadioGeolocationRepository.kt (~122 KB, 2 313 строк)

В одном классе находятся orchestration полного radio scan; сбор Wi-Fi, Cell и BLE; parsing CellInfo и PLMN; обработка BLE scan callbacks/буферов; BeaconDB lookup/fallback; обновление внешних баз; replay/passive capture; хранение последней оценки.

Предлагаемое разделение:
- WifiRadioCollector.
- CellRadioCollector и отдельный parser для CellInfo.
- BleRadioCollector с изолированным владением callback и буферами.
- BeaconDbLookupRepository.
- RadioDatabaseRefreshCoordinator.

Сам RadioGeolocationRepository оставить фасадом, который объединяет снимки сигналов и управляет общей последовательностью сканирования. Особое внимание — конкурентному доступу к BLE-буферам, timeout/cancellation и освобождению scanner callback.

### P2 — UI и карта

- DatabaseScreens.kt (~140 KB, 2 423 строки): разделить экран базы, экран источников, детали радиоточки, сотовые площадки и диалоги.
- SettingsScreens.kt (~100 KB, 1 765 строк): разделить зоны, редактор зоны и настройки по тематическим файлам.
- MapScreens.kt (~82 KB, 1 511 строк): выделить компоненты выбора слоёв/стиля, главную карту и floating controls.
- ClearGpsMapController.kt (~95 KB, 1 816 строк): отделить подготовку GeoJSON/features и специализированные renderer-компоненты для зон, радиоточек и cell sites. Контроллер должен остаться владельцем MapLibre lifecycle и порядка установки слоёв.

## Рекомендуемый порядок работ

1. RadioGeolocationRepository — относительно ясные границы collectors, при этом можно сохранить публичный фасад.
2. DatabaseScreens / SettingsScreens / MapScreens — низкорисковое разбиение UI на файлы с минимальным изменением поведения.
3. ClearGpsApp — извлечь координаторы по одному, после каждого шага проверять Compose compilation и тесты.
4. LocationMonitorService — разделять циклы и state machine только с тестами на переходы и остановку.
5. LocalRadioDatabase — самый большой и рискованный этап; начать с чистых алгоритмов и import/export, затем DAO по доменам.

## Правила безопасного выполнения

- Не менять SQL-схему, индексы, миграции, порядок транзакций и семантику lookup в рамках простого перемещения кода.
- Сохранить существующие API и делегировать вызовы новым компонентам, пока все call sites не мигрируют.
- После каждого логического этапа запускать unit tests и debug build; перед следующим этапом фиксировать результат CI.
- Для сканеров и сервисов проверять cancellation, callback unregistration, закрытие ресурсов и отсутствие повторной регистрации.
- Не делать массовый rename и переименование моделей одновременно с переносом логики.
- Не добавлять абстракции только ради уменьшения размера файла: выносить по самостоятельной ответственности.

## Итог

Самый большой архитектурный долг сосредоточен в LocalRadioDatabase.kt и ClearGpsApp.kt. При этом начинать лучше не с них: сначала извлечь collectors из RadioGeolocationRepository и независимые UI-компоненты. Это даст безопасный шаблон декомпозиции и уменьшит риск регрессий в позиционировании и SQLite.