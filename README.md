# БобрДобр VPN TV (Android TV / Google TV)

Нативный VPN-клиент **БобрДобр VPN** для **Android TV** и **Google TV**, адаптированный под экран 16:9, управление пультом (D-pad) и передачу подписок/конфигураций с телефона по QR-коду в локальной сети.

> Отдельный репозиторий от мобильного клиента [`BobrDobr-VPN-Mobile`](https://github.com/Phoenix1302/BobrDobr-VPN-Mobile).

## Возможности

- **Протоколы**: AmneziaWG (Rust core) и OpenConnect / AnyConnect CSTP+DTLS (Go core).
- **16:9 10-foot UI**: левый боковой `NavigationRail`, двухколоночный Dashboard, сетка шлюзов, overscan-отступы и увеличенная читаемая типографика.
- **Управление пультом (D-pad)**: чёткая рамка фокуса по контуру элементов, автофокус кнопки подключения, захват фокуса в диалогах и прокрутка логов.
- **Импорт с телефона по QR-коду**: встроенный одноразовый локальный HTTP-сервер с токеном — отсканируйте QR-код на экране ТВ и передайте ссылку подписки, `.conf` AmneziaWG или параметры OpenConnect прямо из браузера смартфона.
- **Ссылки без браузера на ТВ**: личный кабинет, продление подписки, GitHub и диагностический дамп передаются на телефон через QR-код.
- **Раздельное туннелирование для ТВ**: приоритетная вкладка `ТВ` (`CATEGORY_LEANBACK_LAUNCHER`), режимы Whitelist / Blacklist.
- **Адаптивный баннер запуска**: белый фон для светлой темы ТВ и чёрный фон для тёмной темы, оригинальный логотип без круглой обводки.
- **Автоподключение и Kill Switch**: `BootReceiver`, 3-уровневый fallback для Keystore на ТВ-приставках, `applicationId = com.bobrdobr.vpn.tv`.
- **Отдельный канал обновлений**: проверяет релизы `Phoenix1302/BobrDobr-VPN-TV` (ассеты `BobrDobr-tv-*.apk`) с проверкой разрешения `REQUEST_INSTALL_PACKAGES`.

## Архитектура

- `:app` — Jetpack Compose UI для Android TV (`LEANBACK_LAUNCHER`, адаптивные PNG-баннеры), `LocalImportServer`, `QrCodeGenerator`, D-pad focus engine.
- `:vpn-core` — `VpnTunnelService`, JNI-мост, `KeystoreManager`, `DiagnosticDumpManager`, маршрутизация.
- `:engine-rust` — скомпилированный `libengine_rust.so` (`arm64-v8a`, `armeabi-v7a`, `x86_64`).
- `:engine-go` — скомпилированный `libengine_go.so` (`arm64-v8a`, `armeabi-v7a`, `x86_64`).

## Сборка через Podman

```powershell
# Сборка debug APK
powershell -ExecutionPolicy Bypass -File .\podman-build.ps1 -Task assembleDebug

# Юнит-тесты
powershell -ExecutionPolicy Bypass -File .\podman-build.ps1 -Task testDebugUnitTest

# Сборка release APK
powershell -ExecutionPolicy Bypass -File .\podman-build.ps1 -Task assembleRelease
```

Выходные APK: `app/build/outputs/apk/debug/BobrDobr-tv-1.0.0-debug.apk` и `app/build/outputs/apk/release/BobrDobr-tv-1.0.0.apk`.

## Установка на Android TV по ADB

```bash
adb connect <TV_IP>:5555
adb install -r BobrDobr-tv-1.0.0.apk
```
