# SiteCheck для Android

Приложение проверяет доступность YouTube, Telegram, Google, WhatsApp, Discord, Instagram и X через текущее сетевое подключение телефона.

## Что показывает
- Время установления HTTPS-соединения (приближённая оценка задержки, не ICMP ping).
- HTTP-код ответа сервера.
- Ошибку, если соединение не удалось.

HTTP 403/404 означает, что сервер ответил, а не что сайт недоступен. Измерение зависит от DNS, TLS, маршрута, VPN и нагрузки.

## Совместимость
- Минимальная версия Android: 6.0 (API 23).
- Проект собирается с Android SDK API 35 и Android Gradle Plugin 8.7.3.
- Приложение не использует API, привязанные к конкретной оболочке Xiaomi. Поэтому оно рассчитано на обычную совместимость Android и должно запускаться на устройствах с HyperOS, если система поддерживает Android API 23 или выше. Фактический запуск на HyperOS 4 не подтверждён тестом на физическом устройстве.

## Сборка APK через GitHub Actions
1. Загрузите **содержимое папки** (включая скрытую `.github`) в корень репозитория.
2. Вкладка **Actions** → **Build APK** → **Run workflow** (также запускается при push в `main`/`master` и в pull request).
3. После сборки скачайте артефакт **SiteCheck-apk** (debug и release APK).

### Подписанный release и GitHub Release
Создайте keystore один раз: `keytool -genkeypair -v -keystore release.jks -alias sitecheck -keyalg RSA -keysize 2048 -validity 10000`
Затем в Settings → Secrets and variables → Actions добавьте секреты: `KEYSTORE_BASE64` (`base64 -w0 release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Без них release-APK будет неподписанным (устанавливать нужно debug).
Чтобы выпустить релиз: `git tag v1.1 && git push origin v1.1` — APK появятся в разделе Releases. Не теряйте keystore: обновления ставятся только с тем же ключом.

## Локальная сборка
Нужны JDK 17, Android SDK Platform 35, Build Tools 35.0.0 и Gradle 8.9 (через wrapper). Из корня проекта выполните:

```bash
./gradlew --no-daemon clean assembleDebug
```

APK появится здесь:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Это исходный проект, не готовый APK. APK считается собранным только после успешного выполнения сборки.
