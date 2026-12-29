# Clear GPS

**Clear GPS — Android-приложение для определения местоположения без GPS по радиосигналам и для повышения устойчивости позиционирования при нестабильном GPS.**

[![GitHub stars](https://img.shields.io/github/stars/MAKAKAIglitch/clear-gps?style=for-the-badge&logo=github)](https://github.com/MAKAKAIglitch/clear-gps/stargazers)
[![GitHub downloads](https://img.shields.io/github/downloads/MAKAKAIglitch/clear-gps/total?style=for-the-badge&logo=github)](https://github.com/MAKAKAIglitch/clear-gps/releases)
[![Build and tests](https://img.shields.io/github/actions/workflow/status/MAKAKAIglitch/clear-gps/android.yml?branch=dev&label=Build%20%26%20tests&style=for-the-badge&logo=githubactions)](https://github.com/MAKAKAIglitch/clear-gps/actions/workflows/android.yml?query=branch%3Adev)

<sub>Downloads counts assets attached to GitHub Releases; GitHub Actions artifacts are not included.</sub>

Приложение использует данные Wi-Fi, сотовых сетей и Bluetooth LE. Когда GPS доступен, Clear GPS анализирует GNSS и может использовать радиопозицию как резервный источник.

## Что умеет

- **Позиционирование без GPS.** Расчёт по совпадениям с локальной базой Wi-Fi, сотовых сетей и BLE.
- **Автоматическое переключение.** В режиме Auto приложение использует радио-оценку, когда надёжный GPS-фикс недоступен.
- **Контроль GPS/GNSS.** Спутники, качество сигналов и экспериментальная оценка аномалий GNSS.
- **Собственная база и карта.** Запись радионаблюдений, координатных точек, история и пользовательские зоны.
- **Дополнительные источники.** Необязательные оценки BeaconDB для Wi-Fi, BLE и поддерживаемых сотовых ячеек, а также поддержка IMU и OBD-II.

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

## Как помочь проекту?

Помощь проекту очень приветствуется — даже небольшие улучшения имеют значение.

- Нашли ошибку или есть идея? [Создайте Issue](https://github.com/MAKAKAIglitch/clear-gps/issues).
- Хотите улучшить приложение? Отправьте Pull Request (PR) с исправлением, новой функцией или улучшением документации.

Перед большой переработкой лучше сначала обсудить её в Issue, чтобы согласовать направление работы.

## English

**Clear GPS is an experimental Android app for locating a device without GPS using Wi-Fi, cellular and Bluetooth LE signals, and for making positioning more resilient when GPS is weak or unavailable.**

It supports radio-based positioning from a local database, automatic fallback from unreliable GNSS, GNSS diagnostics, a map and radio survey tools. Optional BeaconDB lookups can provide additional Wi-Fi, BLE and supported cellular estimates.

In Radio-only mode, the app does not request Android's GPS location provider. To share a calculated position with other apps, Clear GPS uses Android mock-location output. Android marks these locations as mock, and some apps may ignore them.

Accuracy depends on the radio environment, database coverage and Android restrictions. Clear GPS is experimental and does not disable the phone's GPS hardware system-wide or guarantee navigation-grade accuracy.

## How can you help?

Contributions are very welcome. Every improvement helps the project.

- Found a bug or have an idea? [Open an Issue](https://github.com/MAKAKAIglitch/clear-gps/issues).
- Want to improve the app? Submit a Pull Request (PR) with a bug fix, feature, or documentation improvement.

For larger changes, please open an Issue first so we can discuss the approach.

## License

[MIT](LICENSE)
