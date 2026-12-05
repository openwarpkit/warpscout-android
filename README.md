<p align="center">
  <img src="android/app/src/main/res/drawable-nodpi/warpscout_cloud.png" width="200" alt="Облако WarpScout">
</p>

<h1 align="center">WarpScout for Android</h1>

<p align="center">Локальное сканирование WARP-адресов и работа с конфигурациями на Android.</p>

<p align="center">
  <a href="https://github.com/openwarpkit/warpscout-android/actions/workflows/android-ci.yaml"><img src="https://img.shields.io/github/actions/workflow/status/openwarpkit/warpscout-android/android-ci.yaml?branch=android&amp;label=CI" alt="CI"></a>
  <a href="https://github.com/openwarpkit/warpscout-android/releases/latest"><img src="https://img.shields.io/github/v/release/openwarpkit/warpscout-android?filter=android-v*&amp;label=Release" alt="Release"></a>
  <a href="https://github.com/openwarpkit/warpscout-android/releases"><img src="https://img.shields.io/github/downloads/openwarpkit/warpscout-android/total" alt="Downloads"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="License"></a>
</p>

<p align="center"><strong><a href="README_EN.md">English version</a></strong></p>

## О проекте

WarpScout для Android регистрирует и импортирует профили WARP, проверяет адреса и экспортирует конфигурации.

Сканирование выполняется на Android-устройстве. Аккаунты и результаты не сохраняются на сервере OpenWarpKit.

## Возможности

- Пресеты Standard, Durable и Full
- WireGuard, AmneziaWG, AmneziaWG 3.1, MASQUE H3 и MASQUE H2
- IPv4, IPv6, фильтры узлов и стран, свои диапазоны, MTU, DNS и проверка скорости
- Проверка доступности Telegram
- Выбор лучшего адреса по пингу или скорости, перебор открытых или всех известных портов и своя цель пинга внутри туннеля
- Поиск AWG junk и I1
- Поиск MASQUE SNI
- Сканирование WARP-in-WARP
- История сохраняет проверенные адреса при остановке сканирования.
- Отображение, копирование и повторное применение всех параметров завершённого сканирования
- Экспорт конфигураций WireGuard, AmneziaWG, usque и Mihomo. Для совместимых профилей можно скопировать ключ AmneziaVPN, сохранить файл `.vpn` или открыть импорт в AmneziaVPN.
- Экспорт отчёта в TXT, JSON и PNG
- SOCKS-сервер только на loopback-интерфейсе
- Русский и английский интерфейс
- Foreground Service с прогрессом и остановкой операции

## Скриншоты

| Сканирование | Лучший адрес |
| --- | --- |
| <a href="docs/screenshots/dark/scan.png"><img src="docs/screenshots/dark/scan.png" width="144" alt="Стандартное сканирование"></a> | <a href="docs/screenshots/dark/best-endpoint.png"><img src="docs/screenshots/dark/best-endpoint.png" width="144" alt="Данные лучшего адреса"></a> |

<details>
<summary>Ещё скриншоты</summary>

| Регистрация аккаунта | Процесс сканирования |
| --- | --- |
| <a href="docs/screenshots/dark/onboarding.png"><img src="docs/screenshots/dark/onboarding.png" width="144" alt="Экран регистрации аккаунта"></a> | <a href="docs/screenshots/dark/progress.png"><img src="docs/screenshots/dark/progress.png" width="144" alt="Прогресс активного сканирования"></a> |
| История | Инструменты |
| <a href="docs/screenshots/dark/history.png"><img src="docs/screenshots/dark/history.png" width="144" alt="История сканирований"></a> | <a href="docs/screenshots/dark/tools.png"><img src="docs/screenshots/dark/tools.png" width="144" alt="Инструменты поиска и SOCKS"></a> |
| Настройки | Продвинутый режим |
| <a href="docs/screenshots/dark/settings.png"><img src="docs/screenshots/dark/settings.png" width="144" alt="Настройки приложения"></a> | <a href="docs/screenshots/dark/expert.png"><img src="docs/screenshots/dark/expert.png" width="144" alt="Продвинутый режим"></a> |
| Таблица: адреса и пинг | Таблица: регионы и узлы |
| <a href="docs/screenshots/dark/results.png"><img src="docs/screenshots/dark/results.png" width="144" alt="Адреса и пинг в отчёте AWG"></a> | <a href="docs/screenshots/dark/results-nodes.png"><img src="docs/screenshots/dark/results-nodes.png" width="144" alt="Регионы, узлы и расположения в отчёте AWG"></a> |

</details>

## Установка

Скачайте APK из [Android releases](https://github.com/openwarpkit/warpscout-android/releases). Выберите файл для архитектуры устройства или universal APK.

Android-релизы используют теги вида `android-vMAJOR.MINOR.PATCH`. CLI использует upstream-теги вида `vMAJOR.MINOR.PATCH`.

## Поддерживаемые версии Android

| Параметр | Поддержка |
| --- | --- |
| Минимальная версия Android | Android 8.0, API 26 |
| Целевая версия Android | Android 17, API 37 |
| arm64-v8a | Поддерживается |
| armeabi-v7a | Поддерживается |
| x86_64 | Поддерживается |

## Разрешения и приватность

Сетевой доступ используется для регистрации, сканирования, проверки обновлений и SOCKS-трафика. Foreground Service продолжает активную операцию, когда интерфейс не открыт. На Android 13 и новее приложение может запросить разрешение на уведомления с прогрессом.

Account JSON шифруется с помощью AES-GCM и ключа из Android Keystore. Вы выбираете, куда сохранить или передать конфигурацию. Секреты не записываются в Room, DataStore, логи приложения и отчёты об ошибках. История содержит параметры и результаты без данных WARP-аккаунта.

Проверка обновлений читает только релизы `openwarpkit/warpscout-android` с тегами, начинающимися на `android-v`.

## Сборка из исходного кода

Необходимые инструменты:

| Инструмент | Версия |
| --- | --- |
| Go | Версия из `go.mod` |
| JDK | 17 |
| Gradle | 9.5.0 |
| Android Gradle Plugin | 9.3.0 |
| Android SDK | API 37 |
| Android NDK | 28.2.13676358 |

Проверка Go-кода:

```sh
go test ./...
```

Сборка Go Mobile AAR на Linux или macOS:

```sh
./scripts/build-mobile.sh
```

Сборка Go Mobile AAR на Windows:

```powershell
./scripts/build-mobile.ps1
```

Сборка debug APK:

```sh
./android/gradlew -p android :app:assembleDebug
```

AAR собирается для `android/arm64`, `android/arm` и `android/amd64`. Android-проект упаковывает их как `arm64-v8a`, `armeabi-v7a` и `x86_64`.

## Выпуск релиза

Отправьте тег, например `android-v1.0.0`. Workflow определит `versionName` и `versionCode`, соберёт AAR и четыре варианта APK, подпишет APK, проверит подпись и native libraries, выполнит smoke test на x86_64 emulator, создаст контрольные суммы и provenance, затем опубликует GitHub Release.

Ключ подписи передаётся через GitHub Secrets. Ручной запуск workflow собирает неподписанный universal APK и не создаёт релиз.

## Upstream и атрибуция

WARPSCOUT for Android is an independent OpenWarpKit project based on the WARPSCOUT CLI.

Original project: https://github.com/vernette/warpscout

Original author: Nikita S. (@vernette)

This repository is not an official Android release maintained by the upstream author.

Репозиторий сохраняет исходную Git-историю и лицензию. Правила синхронизации и текущая базовая ревизия указаны в [UPSTREAM.md](docs/development/UPSTREAM.md).

- [Обход блокировок](docs/ru/blocking.md) - маскировка AmneziaWG, `-gen-i1`, junk-пакеты, `find-junk`, [параметры AmneziaWG 3.1 (`-p awg31`)](docs/ru/blocking.md#amneziawg-31--p-awg31)

## Авторы и зависимости

OpenWarpKit поддерживает Android-приложение и изменения для Android. [Nikita S. (@vernette)](https://github.com/vernette) является автором оригинального WARPSCOUT CLI.

Сохранены прямые ссылки из Credits оригинального проекта:

- [Cloudflare WARP](https://one.one.one.one/)
- [puzige/CloudflareWarpSpeedTest](https://github.com/puzige/CloudflareWarpSpeedTest)
- ampetelin/warp-endpoint-checker (исходный репозиторий недоступен)
- [TheyCallMeSecond/WARP-Endpoint-IP](https://github.com/TheyCallMeSecond/WARP-Endpoint-IP)
- [SagePtr/mini_quic_generator](https://github.com/SagePtr/mini_quic_generator)
- [Diniboy1123/usque](https://github.com/Diniboy1123/usque)
- [nellimonix/base-relay](https://github.com/nellimonix/base-relay)
- [amnezia-vpn/amneziawg-go](https://github.com/amnezia-vpn/amneziawg-go)
- [charmbracelet/bubbletea](https://github.com/charmbracelet/bubbletea)

Android-интеграция использует [Go Mobile](https://pkg.go.dev/golang.org/x/mobile/cmd/gomobile), [Jetpack Compose](https://developer.android.com/compose), [Hilt](https://developer.android.com/training/dependency-injection/hilt-android), [Room](https://developer.android.com/training/data-storage/room) и [DataStore](https://developer.android.com/topic/libraries/architecture/datastore).

Уведомления о распространяемых зависимостях находятся в [THIRD_PARTY_NOTICES.md](docs/legal/THIRD_PARTY_NOTICES.md).

## Лицензия

Проект распространяется по лицензии MIT. Исходная строка copyright Nikita S. сохранена в [LICENSE](LICENSE). OpenWarpKit является автором Android-приложения и изменений, но не оригинального CLI.
