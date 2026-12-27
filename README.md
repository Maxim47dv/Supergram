# Supergram 0.18

Неофициальный клиент Telegram для Android 7.0+ ARM64.

[Скачать APK для ARM64](https://github.com/Maxim47dv/Supergram/releases/download/v0.18/Supergram-0.18-arm64.apk) · [Все версии](https://github.com/Maxim47dv/Supergram/releases)

## Исправления в 0.18

- Фирменный логотип в свёрнутой шапке историй; заменён и старый запасной графический ресурс.
- Название Telegram в локализованном заголовке подключения заменяется на Supergram без изменения статусов и анимаций.
- [Версия 0.17 остаётся доступной](https://github.com/Maxim47dv/Supergram/releases/tag/v0.17).

## Исправления в 0.17

- Название Supergram в шапке при подключении и обновлении, включая переходы в блоке историй.
- Фирменный логотип Supergram на системной заставке Android 12+ в светлой и тёмной темах.
- Интерфейс и функциональность 0.16 сохранены. [Предыдущая версия](https://github.com/Maxim47dv/Supergram/releases/tag/v0.16).

## iOS-inspired interface (0.16)

Android ARM64 preview, AfatDebug. The workflow compares the signing certificate with 0.17 and verifies the package and ABI before publishing. The debug signing key is shared upstream and cannot establish publisher identity.

- Full-width push and pop transitions with a lighter edge-swipe threshold. Custom transitions, scroll guards and predictive back stay with the host.
- Adaptive tab labels, unread indicators, search controls, profile headers, contact and call rows, grouped settings and system font scaling in alerts.
- A square Supergram mark on the welcome screen, a width-limited action button and revised phone entry.


- Unified light/dark palette for chat list, settings, contacts, calls, profiles, search, alerts, and message composer.
- Custom Android vector icons for the main tabs, back, attachment, and send actions; existing navigation and badges remain intact.
- Existing Island and plugin features remain available. Disable iOS style in Supergram appearance settings and restart the app to restore the previous visual treatment.
- Original artwork; no Apple system assets or fonts included. Design references: [Apple HIG](https://developer.apple.com/design/human-interface-guidelines/).

## Остров чата

1. Откройте меню сообщения и выберите **На Остров**. Добавьте свою подпись. Для задачи выберите **Дело**.
2. Нажмите на тёмную кнопку с закладкой вверху чата. Число показывает количество меток, кольцо вокруг закладки — долю выполненных дел.
3. Нажмите на запись, чтобы вернуться к исходному сообщению. Кружок слева завершает дело или возвращает его в работу. Карандаш позволяет изменить подпись, изменить статус или убрать метку.

В каждом чате или теме доступно до 64 меток на аккаунт. Они сохраняются на этом устройстве до выхода из аккаунта. Supergram хранит идентификатор сообщения, дату, статус и вашу подпись. Участники чата их не видят. Если подпись пустая, приложение может показать текст уже загруженного сообщения или его номер. Содержимое сообщений и файлы в метку не копируются. Если оригинал удалён, восстановить его через Остров нельзя.

Метки недоступны в секретных чатах, для защищённых, платных, временных и одноразовых сообщений. Остров можно открыть через меню обычного чата, даже если на верхнюю панель возвращена кнопка переводчика.

## Настройки

Нажмите на шестерёнку в списке диалогов. Поиск работает сразу по всем разделам. В разделе **Вид** есть палитра «Лёд», округлые сообщения в стиле iOS, прозрачность и предпросмотр. В разделе **Чаты** можно скрыть счётчик, отключить текст без подписи и выбрать кнопку в шапке.

Удерживайте шестерёнку, чтобы скрыть текст и миниатюры в списке чатов. Удерживайте кнопку Острова или перевода для вставки одной из 24 личных фраз. Перевод входящих сообщений и черновика доступен на Острове и в меню чата. Переводчик поддерживает 15 языков, загрузку моделей по Wi-Fi и возврат исходного черновика.

## Сборка

Исходники изменений находятся в [Supergram/fork](Supergram/fork). Основа — [Telegram Android](https://github.com/DrKLO/Telegram/tree/7be672ead283d022812d75c729d3a04dd4c2a2c6). Движок плагинов и его лицензия описаны в [PROVENANCE](Supergram/fork/vendor/zastogram/PROVENANCE.txt). Лицензия GPL-2.0.

В GitHub Actions задайте секреты SUPERGRAM_API_ID и SUPERGRAM_API_HASH для своего приложения. Сборка Build Supergram APK запускается при обновлении main или вручную. Сценарий получает закреплённый исходный код с подмодулями, применяет prepare.py, собирает ARM64 и запускает тесты. Подготовленный каталог Telegram содержит реквизиты приложения. Держите его вне публичных коммитов.

Это тестовая сборка AfatDebug с ключом из исходного проекта Telegram. Для собственной публикации настройте отдельный закрытый ключ и храните его вне репозитория.
