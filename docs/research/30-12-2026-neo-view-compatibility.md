# Neo View export compatibility — 30-12-2026

## Проверка существующих форматов

Проверены актуальные исходники MAKAKAIglitch/neo-view (main) и MAKAKAIglitch/clear-gps (dev).

- Neo View 0.4.0 экспортирует все видимые записи одним CSV с колонками type, identifier, latitude, longitude, observed, source, properties.
- Экспорт выделенной области доступен в том же CSV-формате и дополнительно в GeoJSON FeatureCollection с Point-геометрией; свойства включают тип, идентификатор, время наблюдения, источник и исходные поля записи.
- Neo View импортирует CSV, SQLite/DB и ZIP с CSV/SQLite, включая схему NeoStumbler Room (Report + PositionEntity + CellTowerEntity / WifiAccessPointEntity / BluetoothBeaconEntity).
- Clear GPS уже импортирует нативный NeoStumbler CSV/ZIP, WiGLE CSV/SQLite и полную SQLite-копию Clear GPS. Однако объединённый CSV и GeoJSON, создаваемые Neo View, не соответствовали существующим CSV-парсерам Clear GPS; прямой импорт GeoJSON отсутствовал.

## Совместимость, добавленная в Clear GPS

- Добавлено распознавание CSV Neo View по заголовку и преобразование Wi-Fi, сотовых и Bluetooth-записей в существующий импортный pipeline NeoStumbler.
- Добавлен импорт GeoJSON FeatureCollection, созданного экспортом выделенной области Neo View. Обрабатываются только Point features с поддерживаемыми radio kind.
- Сохраняются исходные координаты, время наблюдения, доступные идентификаторы, RSSI, частота/SSID и поля cell/beacon, когда они присутствуют в properties.
- Для импортированных записей используется отдельный источник Neo View CSV / Neo View GeoJSON и the same neostumbler-import provenance used by the existing native NeoStumbler importer. Импорт объединяет данные с текущей локальной базой и не заменяет её.
- Неизвестные/неполные cell-идентификаторы не дополняются выдуманными MCC/MNC/LAC/Cell ID: такие строки пропускаются текущей строгой проверкой cell identity.
- Ограничения существующего CSV-пути Clear GPS сохраняются; это не потоковый импорт многогигабайтных файлов.

## Проверки

Добавлены тесты для объединённого Neo View CSV и area GeoJSON. Результаты сборки/CI фиксируются после выполнения GitHub Actions.

В заметке нет пользовательских данных, реальных радиоидентификаторов или координат.


## Дополнительная проверка сотовых полей Neo View — 31-12-2026

Повторная сверка экспортного формата с обработчиком Clear GPS выявила неполный набор алиасов полей cell properties: импорт учитывал mobileCountryCode/mcc и mobileNetworkCode/mnc, но не варианты mobileCountryCodeStr, mobileNetworkCodeStr, mccStr, mncStr. Также расширено чтение TAC и PCI/PSC-полей.

Исправление не синтезирует идентификаторы: запись принимается только при наличии полного набора RAT, MCC, MNC, area code и cell ID. Добавлен тест GeoJSON с двумя различными LTE cell ID, разными координатами и строковыми алиасами MCC/MNC; он проверяет, что в локальной БД создаются две отдельные вышки.

## Текущее состояние — 31-12-2026

По запросу пользователя поддержка импорта Neo View удалена из Clear GPS: отключено автоматическое распознавание объединённого CSV и GeoJSON, удалены адаптеры и связанные тесты. Поддержка нативного NeoStumbler CSV/ZIP и WiGLE CSV/SQLite сохранена. Исторические результаты проверки формата выше оставлены как журнал ранее выполненной работы.
