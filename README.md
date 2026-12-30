# Clear GPS

**Clear GPS is an experimental Android app for positioning without GPS using radio signals, and for making location tracking more resilient when GPS is weak or unavailable.**

[![GitHub stars](https://img.shields.io/github/stars/MAKAKAIglitch/clear-gps?style=for-the-badge&logo=github)](https://github.com/MAKAKAIglitch/clear-gps/stargazers)
[![GitHub downloads](https://img.shields.io/github/downloads/MAKAKAIglitch/clear-gps/total?style=for-the-badge&logo=github)](https://github.com/MAKAKAIglitch/clear-gps/releases)
[![Build and tests](https://img.shields.io/github/actions/workflow/status/MAKAKAIglitch/clear-gps/android.yml?branch=dev&label=Build%20%26%20tests&style=for-the-badge&logo=githubactions)](https://github.com/MAKAKAIglitch/clear-gps/actions/workflows/android.yml?query=branch%3Adev)

<sub>Download counts include assets attached to GitHub Releases. GitHub Actions artifacts are not included.</sub>

Clear GPS uses Wi-Fi, cellular network and Bluetooth LE data. When GPS is available, it can analyse GNSS and use radio-based positioning as a fallback.

## Features

- **GPS-independent positioning.** Estimates location by matching observations against a local database of Wi-Fi access points, cellular cells and BLE devices.
- **Automatic source switching.** In Auto mode, the app can use a radio-based estimate when a reliable GPS fix is unavailable.
- **GPS/GNSS diagnostics.** Satellite information, signal quality and experimental GNSS anomaly assessment.
- **Local database and map.** Record radio observations and location points, review history and manage custom zones.
- **Additional data sources.** Optional BeaconDB estimates for Wi-Fi, BLE and supported cellular cells, plus IMU and OBD-II support.

## Positioning modes

Clear GPS supports GPS, Auto and Radio-only modes. In Radio-only mode, the app does not request coordinates from Android's GPS provider; it estimates location using available radio data.

To share a calculated position with other apps, Clear GPS uses Android's mock-location mechanism. Android marks these coordinates as mock locations, and some apps may ignore them.

## Important notes

- This is an experimental project. Accuracy depends on available radio signals, local database coverage, external data sources and Android restrictions.
- Clear GPS does not turn off the phone's GPS hardware system-wide and does not guarantee navigation-grade accuracy.
- Radio observations and the local database are stored on the device. When online sources are explicitly enabled, the radio identifiers they require are sent to the corresponding services.
- The online map downloads tiles from the selected map provider. That provider can see your IP address and the requested map area.

## Installation and build

Requires **Android 8.0 (API 26) or later**.

A ready-to-use Debug APK may be available in [GitHub Actions](https://github.com/MAKAKAIglitch/clear-gps/actions) after a successful build for the selected commit.

For a local build, you need **JDK 17** and the Android SDK with **Platform 36**.

Linux / macOS:

```bash
./gradlew assembleDebug
```

Windows:

```bat
gradlew.bat assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Contributing

Contributions are welcome — even small improvements make a difference.

- Found a bug or have an idea? [Open an Issue](https://github.com/MAKAKAIglitch/clear-gps/issues).
- Want to improve the app? Submit a Pull Request (PR) with a bug fix, feature or documentation improvement.

For larger changes, please open an Issue first so we can discuss the proposed approach.

## Русский

**Clear GPS — экспериментальное Android-приложение для определения местоположения без GPS по радиосигналам и повышения устойчивости позиционирования при слабом или нестабильном GPS.**

Приложение использует данные Wi-Fi, сотовых сетей и Bluetooth LE. Когда GPS доступен, Clear GPS анализирует GNSS и может использовать радиопозиционирование как резервный источник.

## Возможности

- **Позиционирование без GPS.** Расчёт местоположения по совпадениям с локальной базой Wi-Fi, сотовых сетей и BLE.
- **Автоматическое переключение.** В режиме Auto приложение использует радио-оценку, когда надёжный GPS-фикс недоступен.
- **Контроль GPS/GNSS.** Информация о спутниках, качестве сигналов и экспериментальная оценка аномалий GNSS.
- **Собственная база и карта.** Запись радионаблюдений и координатных точек, история и пользовательские зоны.
- **Дополнительные источники.** Необязательные оценки BeaconDB для Wi-Fi, BLE и поддерживаемых сотовых ячеек, а также поддержка IMU и OBD-II.

## Режимы позиционирования

Clear GPS поддерживает режимы «GPS», «Auto» и «Только радио». В режиме «Только радио» приложение не запрашивает координаты у GPS-провайдера Android и строит оценку по доступным радиоданным.

Для передачи рассчитанной координаты другим приложениям используется механизм Android mock location. Android помечает такую координату как фиктивную, и некоторые приложения могут её игнорировать.

## Важно знать

- Проект экспериментальный. Точность зависит от доступных радиосигналов, покрытия локальной базы, внешних источников и ограничений Android.
- Clear GPS не выключает GPS-модуль телефона для всей системы и не гарантирует навигационную точность.
- Радионаблюдения и локальная база хранятся на устройстве. При отдельном включении сетевых источников необходимые им радиоидентификаторы отправляются соответствующим сервисам.
- Онлайн-карта загружает тайлы у выбранного картографического провайдера. Провайдер видит IP-адрес и запрашиваемую область карты.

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

## Как помочь проекту?

Помощь проекту очень приветствуется — даже небольшие улучшения имеют значение.

- Нашли ошибку или есть идея? [Создайте Issue](https://github.com/MAKAKAIglitch/clear-gps/issues).
- Хотите улучшить приложение? Отправьте Pull Request (PR) с исправлением, новой функцией или улучшением документации.

Перед большой переработкой лучше сначала обсудить её в Issue, чтобы согласовать направление работы.

## License

[MIT](LICENSE)
