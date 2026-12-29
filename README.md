# Clear GPS

**Clear GPS — Android-приложение для определения местоположения без GPS по радиосигналам и для повышения устойчивости позиционирования при нестабильном GPS.**

Приложение использует данные Wi-Fi, сотовых сетей и Bluetooth LE. Когда GPS доступен, Clear GPS анализирует GNSS и может использовать радиопозицию как резервный источник.

## Что умеет

- **Позиционирование без GPS.** Расчёт по совпадениям с локальной базой Wi-Fi, сотовых сетей и BLE.
- **Автоматическое переключение.** В режиме Auto приложение использует радио-оценку, когда надёжный GPS-фикс недоступен.
- **Контроль GPS/GNSS.** Спутники, качество сигналов и экспериментальная оценка аномалий GNSS.
- **Собственная база и карта.** Запись радионаблюдений, координатных точек, история и пользовательские зоны.
- **Дополнительные источники.** Необязательные оценки BeaconDB и OpenCellID, а также поддержка IMU и OBD-II.

## Как работает позиционирование

Clear GPS поддерживает режимы с GPS, автоматический режим и режим «Только радио». В режиме «Только радио» само приложение не запрашивает координаты у GPS-провайдера Android и строит оценку по доступным радиоданным.

Для передачи рассчитанной координаты другим приложениям используется механизм Android mock location. Такая координата помечается Android как фиктивная, а некоторые приложения могут её игнорировать.

## Важно знать

- Проект экспериментальный. Точность зависит от доступных радиосигналов, качества локальной базы, внешних источников и ограничений Android.
- Clear GPS не выключает GPS-модуль телефона для всей системы и не гарантирует навигационную точность.
- Радионаблюдения и локальная база хранятся на устройстве. При отдельном включении сетевых источников необходимые им радиоидентификаторы отправляются соответствующим сервисам.
- Онлайн-карта загружает тайлы у выбранного картографического провайдера; провайдер видит IP-адрес и запрашиваемую область карты.

## Установка и сборка

Требуется **Android 8.0 (API 26) или новее**.

Готовый Debug APK можно получить в [GitHub Actions](https://github.com/MAKAKAIglitch/clear-gps/actions), если для выбранного коммита завершилась успешная сборка.

Для локальной сборки нужны **JDK 17** и Android SDK с **Platform 36**.

Linux / macOS:

```bash
./gradlew assembleDebug
```

Windows:

```bat
gradlew.bat assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

## English

**Clear GPS is an experimental Android app for locating a device without GPS using Wi-Fi, cellular and Bluetooth LE signals, and for making positioning more resilient when GPS is weak or unavailable.**

It supports radio-based positioning from a local database, automatic fallback from unreliable GNSS, GNSS diagnostics, a map and radio survey tools. Optional BeaconDB and OpenCellID lookups can provide additional estimates.

In Radio-only mode, the app does not request Android's GPS location provider. To share a calculated position with other apps, Clear GPS uses Android mock-location output. Android marks these locations as mock, and some apps may ignore them.

Accuracy depends on the radio environment, database coverage and Android restrictions. Clear GPS is experimental and does not disable the phone's GPS hardware system-wide or guarantee navigation-grade accuracy.

## License

[MIT](LICENSE)
