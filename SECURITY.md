# Безопасность Supergram

## Как сообщить об уязвимости

Откройте [Security](https://github.com/Maxim47dv/Supergram/security). Если видна кнопка **Report a vulnerability**, отправьте закрытый отчёт. Если её нет, [создайте запрос](https://github.com/Maxim47dv/Supergram/issues/new) только с вопросом «Как связаться с автором по вопросу безопасности?». Передайте детали по закрытому каналу после ответа владельца.

В закрытом отчёте укажите адрес страницы или версию приложения, условия, последствия и короткий пример на тестовых данных. Не присылайте переписку, номера телефонов, пароли, коды входа, QR-коды, ключи или файлы сеансов.

## Перед установкой

Supergram — независимый неофициальный клиент Telegram. [Версия 0.20](https://github.com/Maxim47dv/Supergram/releases/tag/v0.20) — тестовая сборка Android ARM64 с общим отладочным ключом. Такой ключ не подтверждает личность издателя. Сверьте SHA-256 файла с данными релиза. При несовпадении не устанавливайте APK. Совпадение подтверждает соответствие опубликованной сумме и не гарантирует безопасность кода. Сторонние Python-плагины могут выполнять код в клиенте. Проверьте происхождение и исходники расширения перед включением.

## Website and release reports

Use **Report a vulnerability** on the [Security page](https://github.com/Maxim47dv/Supergram/security) if available. Otherwise, ask for a private channel in [Issues](https://github.com/Maxim47dv/Supergram/issues/new) without posting details. Share the affected URL or version, impact and a minimal example using test data privately. Never include chat logs, account identifiers, credentials or session data.

The site compares local files to GitHub release digests. The v0.20 checksum is also pinned in the generator. A compromised publisher, repository or hosting account could change a future build and its checksum. The public debug key used for v0.20 does not authenticate the publisher. Review source and signing provenance before installing. [Website controls and limitations](site/README.md).
