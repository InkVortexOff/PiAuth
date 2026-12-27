# PiAuth

[![Paper](https://img.shields.io/badge/Paper-26.2-2f6fb3?style=flat-square)](https://papermc.io/)
![Minecraft](https://img.shields.io/badge/Minecraft-26.2-3fa34d?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square)
![Version](https://img.shields.io/badge/version-2.0.0-blue?style=flat-square)

Плагин авторизации игроков для Paper: регистрация и вход по паролю, сессии, защита от подбора и мультиаккаунтов. Пароли хранятся в виде bcrypt-хеша, данные — в локальной SQLite-базе `piauth.db`. Вход доступен и через чат, и через диалоговое окно (Dialog API).

[Скачать последний релиз](https://github.com/InkVortexOff/PiAuth/releases/latest) · [Все релизы](https://github.com/InkVortexOff/PiAuth/releases) · [Сообщить о проблеме](https://github.com/InkVortexOff/PiAuth/issues)

## Возможности

- **Регистрация и вход** — `/piauth register` и `/piauth login`, плюс диалоговое окно входа.
- **Безопасное хранение** — пароли в bcrypt-хеше (с солью), база SQLite.
- **Защита от подбора** — лимит попыток (`max-login-attempts`), пауза между попытками и отключение игрока до входа.
- **Сессии** — повторный вход не требуется до истечения `session-duration-minutes` (120 минут).
- **Анти-мультиаккаунт** — не больше `max-accounts-per-ip` (2) аккаунтов с одного IP.
- **Смена и сброс пароля** — `/piauth changepassword` и административный `/piauth resetpassword`.
- **История входов** — хранится `login-history-retention-days` (30) дней.
- **Служебные команды** — `info`, `altnicks` (связанные ники) и `debug` для администраторов.

## Команды

| Команда | Описание |
| --- | --- |
| `/piauth register <пароль>` | Зарегистрироваться (алиас: `auth`) |
| `/piauth login <пароль>` | Войти |
| `/piauth changepassword <старый> <новый>` | Сменить пароль |
| `/piauth resetpassword <ник> <новый_пароль>` | Сбросить пароль игрока (админ) |
| `/piauth info` | Информация об аккаунте |
| `/piauth altnicks` | Связанные аккаунты (альт-ники) |
| `/piauth debug` | Режим отладки |

## Права

| Право | Назначение |
| --- | --- |
| `piauth.use` | Базовые команды (по умолчанию все) |
| `piauth.score` | Просмотр информации |
| `piauth.admin` | Административные команды |
| `piauth.debug` | Доступ к отладке |
| `piauth.*` | Все права PiAuth |

## Установка

1. Скачайте `PiAuth-2.0.0.jar` со страницы релизов.
2. Положите jar в папку `plugins/` сервера Paper.
3. Установите библиотеку [PiLib](https://github.com/InkVortexOff/PiLib).
4. Запустите сервер. Настройки — в `plugins/PiAuth/config.yml`, база — `piauth.db`.

## Конфигурация

```yaml
settings:
  max-login-attempts: 3
  min-password-length: 4
  max-password-length: 32
  login-timeout-seconds: 60
  attempt-cooldown-seconds: 5
  session-duration-minutes: 120
  max-accounts-per-ip: 2
  login-history-retention-days: 30

messages:
  prefix: "&6&lPiAuth &8» &r"
```

## Сборка из исходников

```bash
mvn clean package
```

Готовый jar появится в `target/PiAuth-2.0.0.jar`. Перед сборкой установите `pi-lib` (`mvn install`).

## Автор

Разработано студией **InkVortexOff** — автор **f1xal**.

## Лицензия

MIT — см. файл [LICENSE](LICENSE).
