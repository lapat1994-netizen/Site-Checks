<img width="1672" height="941" alt="a_sleek_tech_themed_logo_banner_dark_metallic_f" src="https://github.com/user-attachments/assets/eb93ece6-27a8-44b0-ba20-ac5abdd8087d" />
<div align="center">

# SiteCheck

**Мониторинг доступности сайтов и качества соединения на Android**

[![Build APK](https://github.com/lapat1994-netizen/Site-Checks/actions/workflows/main.yml/badge.svg)](https://github.com/lapat1994-netizen/Site-Checks/actions/workflows/main.yml)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white)](https://www.android.com/)
[![License](https://img.shields.io/badge/Project-SiteCheck-ff4b5b)](https://github.com/lapat1994-netizen/Site-Checks)

**[⬇ Скачать последнюю сборку APK](https://github.com/lapat1994-netizen/Site-Checks/actions/workflows/main.yml)**

</div>

---

## О приложении

SiteCheck быстро проверяет, отвечают ли популярные интернет-сервисы, и показывает время до первого HTTPS-ответа.

### Возможности

- Проверка YouTube, Telegram, Google, WhatsApp, Discord, Instagram, ChatGPT и Claude.
- Измерение времени ответа в миллисекундах.
- Цветовые индикаторы состояния соединения.
- Проверка через текущий сетевой маршрут, в том числе VPN, если приложение добавлено в список приложений, маршрутизируемых через VPN.
- Иконки сайтов, ручное обновление и обновление жестом.
- Минималистичный тёмный интерфейс.

> **Важно:** значение в миллисекундах — это время до первого HTTPS-ответа, а не классический ICMP ping. На результат влияют DNS, VPN, маршрут, сеть и скорость ответа сервера. Статус VPN показывает наличие VPN-транспорта Android, но не определяет конкретное VPN-приложение и не подтверждает маршрут запросов самого приложения.

## Скачать APK

1. Откройте **[GitHub Actions](https://github.com/lapat1994-netizen/Site-Checks/actions/workflows/main.yml)**.
2. Выберите последний успешный запуск **Build APK**.
3. В разделе **Artifacts** скачайте **SiteCheck-APK**.
4. Распакуйте ZIP и установите APK на Android.

Артефакты GitHub Actions хранятся ограниченное время. Для постоянной публикации сборки используйте раздел Releases.

## Совместимость

- Android 6.0 (API 23) и выше.
- Проект использует стандартные Android API и не привязан к конкретной оболочке производителя.

## Сборка проекта

Требуются JDK 17 и Android SDK Platform 35.

```bash
./gradlew --no-daemon assembleDebug
```

Готовый APK: `app/build/outputs/apk/debug/app-debug.apk`.

## ❤️ Поддержать разработчика

Если SiteCheck оказался полезным, вы можете добровольно поддержать дальнейшую разработку проекта.

<div align="center">

# ⬇️⬇️

## ❤️ [ПОДДЕРЖАТЬ SITECHECK ЧЕРЕЗ Т-БАНК](https://t.tb.ru/pm_short/z3bQdekACo)

# ⬇️⬇️

*Любая поддержка помогает развивать проект, исправлять ошибки и добавлять новые возможности. Спасибо!*

</div>

---

## Разработчик

<div align="center">

**BY LAPAT**

Создано с вниманием к простоте, скорости и удобству.

</div>
