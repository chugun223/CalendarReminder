# CalendarReminder

Личный календарь событий и напоминаний на Spring Boot. Приложение позволяет регистрироваться, вести список событий, создавать для них напоминания и получать уведомления по электронной почте и в браузере с учётом часового пояса пользователя.

Word-версия документации с описанием классов, констант и методов: [`docs/Документация.docx`](docs/Документация.docx).

## Возможности

- **Пользователи**
  - регистрация с валидацией логина, email и пароля (пароль хранится в виде BCrypt-хэша);
  - вход через форму и выход из системы (сессионная аутентификация, `JSESSIONID`);
  - выбор часового пояса (по умолчанию `UTC`);
  - полная изоляция данных: пользователь видит и изменяет только свои события и напоминания.
- **События**
  - создание, редактирование, удаление и просмотр;
  - поиск по названию (без учёта регистра) и диапазону дат;
  - при создании события автоматически создаётся напоминание на время события с текстом, равным названию события;
  - при удалении события его напоминания удаляются каскадно.
- **Напоминания**
  - создание, редактирование и удаление в рамках события;
  - хранение статусов отправки: `emailSent` (письмо отправлено) и `browserNotified` (браузерное уведомление показано и подтверждено);
  - при редактировании напоминания оба статуса сбрасываются, чтобы уведомление сработало заново.
- **Уведомления**
  - **Email**: планировщик раз в 10 секунд проверяет неотправленные напоминания, сравнивает время с текущим моментом в часовом поясе владельца и асинхронно отправляет письмо;
  - **Браузерные**: страница календаря раз в 10 секунд опрашивает `/api/notifications/pending`, показывает системное уведомление (Notification API) и toast на странице, затем подтверждает показ запросом `/api/notifications/{id}/ack`.
- **Веб-интерфейс (Thymeleaf)**
  - страницы входа и регистрации, календарь с фильтрами;
  - выпадающий список часовых поясов, кнопка включения браузерных уведомлений;
  - диалоги выбора даты/времени и подтверждения удаления, автообновление статусов напоминаний.
- **API и документация**
  - REST API с единым JSON-форматом ошибок;
  - OpenAPI-спецификация и Swagger UI (springdoc).
- **Инфраструктура**
  - миграции схемы БД через Liquibase;
  - запуск в Docker / Docker Compose;
  - модульные и API-тесты.

## Технологический стек

| Слой | Технологии |
|------|------------|
| Язык и платформа | Java 21, Spring Boot 4.2.0, Maven |
| Web | Spring Web MVC, Thymeleaf, Spring Security (сессии, BCrypt) |
| Данные | Spring Data JPA (Hibernate), PostgreSQL 15, Liquibase |
| Валидация | Jakarta Bean Validation |
| Почта | Spring Mail (`JavaMailSender`) |
| Документация API | springdoc-openapi 3.2.1 (Swagger UI) |
| Тестирование | JUnit 5, Mockito, Spring Boot Test, Rest Assured 6.0.1 |
| Прочее | Lombok, Docker, Docker Compose |

## Архитектура

Приложение построено по слоистой схеме:

- `controller` — REST-контроллеры (`/api/**`) и MVC-контроллеры для Thymeleaf-страниц;
- `service` — бизнес-логика, транзакции, планировщик и отправка почты;
- `repository` — Spring Data JPA репозитории с JPQL-запросами;
- `entity` — JPA-сущности `User`, `Event`, `Reminder`;
- `dto` — запросы, ответы и маппер `DtoMapper`;
- `exception` — доменные исключения и глобальный обработчик `GlobalExceptionHandler`;
- `config` — конфигурация безопасности и часов (`Clock`);
- `security` — загрузка пользователя для Spring Security.

Все даты и время хранятся в БД как `TIMESTAMP` без зоны, а JVM приложения работает в UTC (`TimeZone.setDefault(UTC)` и `hibernate.jdbc.time_zone: UTC`). Время напоминания считается наступившим, когда `remindAt` в часовом поясе пользователя (`ZoneId`) не позже текущего момента.

## Модель данных

```
users (1) ──< events (1) ──< reminders
```

| Таблица | Поля |
|---------|------|
| `users` | `id`, `username` (уникальный), `email` (уникальный), `password`, `timezone` (по умолчанию `UTC`), `created_at` |
| `events` | `id`, `user_id` → `users.id`, `title`, `description`, `event_datetime`, `created_at`, `updated_at` |
| `reminders` | `id`, `event_id` → `events.id`, `remind_at`, `message`, `email_sent`, `browser_notified`, `created_at` |

Миграции Liquibase находятся в `src/main/resources/liquibase/` и подключаются через `master-changelog.xml`. Схема при старте проверяется Hibernate (`ddl-auto: validate`).

## Запуск

### Требования

- JDK 21 (или только Docker — для запуска в контейнере);
- Docker и Docker Compose;
- Maven не обязателен: используется Maven Wrapper (`mvnw` / `mvnw.cmd`).

### 1. Переменные окружения

Создайте файл `.env` в корне проекта на основе `.env.example`:

```powershell
Copy-Item .env.example .env
```

```bash
cp .env.example .env
```

| Переменная | Назначение | Значение по умолчанию |
|------------|------------|------------------------|
| `POSTGRES_DB` | Имя базы данных | — (задаётся в `.env`) |
| `POSTGRES_USER` | Пользователь PostgreSQL | — (задаётся в `.env`) |
| `POSTGRES_PASSWORD` | Пароль PostgreSQL | — (задаётся в `.env`) |
| `MAIL_HOST` | SMTP-хост | `localhost` |
| `MAIL_PORT` | SMTP-порт | `1025` |
| `MAIL_USERNAME` | Логин SMTP | пусто |
| `MAIL_PASSWORD` | Пароль SMTP | пусто |
| `MAIL_FROM` | Адрес отправителя | `calendar-reminder@example.com` |
| `MAIL_SMTP_AUTH` | Включить SMTP-аутентификацию | `false` |
| `MAIL_STARTTLS` | Включить STARTTLS | `false` |
| `MAIL_SSL_ENABLE` | Включить SSL | `false` |
| `MAIL_CONNECTION_TIMEOUT_MS` | Таймаут подключения к SMTP, мс | `10000` |
| `MAIL_READ_TIMEOUT_MS` | Таймаут чтения SMTP, мс | `10000` |
| `MAIL_WRITE_TIMEOUT_MS` | Таймаут записи SMTP, мс | `10000` |
| `MAIL_DISPATCH_ENABLED` | Включить планировщик рассылки email-напоминаний | `true` |

`application.yaml` подхватывает `.env` из рабочей директории автоматически (`optional:file:.env[.properties]`).

### 2. Локальный запуск

1. Поднимите базу данных:

   ```bash
   docker compose up -d db
   ```

   PostgreSQL будет доступен на `localhost:5434`.

2. Запустите приложение:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   ```bash
   ./mvnw spring-boot:run
   ```

3. Откройте в браузере:
   - приложение — http://localhost:8080 (перенаправит на `/login`);
   - регистрация — http://localhost:8080/registration;
   - Swagger UI — http://localhost:8080/swagger-ui.html.

### 3. Запуск в Docker

```bash
docker compose up --build
```

Сервис `db` (PostgreSQL 15) и сервис `app` (сборка из `Dockerfile`: Maven-сборка → JRE 21) будут запущены вместе. Приложение доступно на http://localhost:8080, база — на `localhost:5434`. Внутри сети Docker приложение подключается к `db:5432`.

### 4. Настройка почты

Для реального почтового ящика укажите `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`.

Если SMTP недоступен, приложение продолжает работать: ошибка отправки логируется, флаг `emailSent` остаётся `false`, и планировщик повторяет попытку на следующем цикле. Браузерные уведомления от почты не зависят. Чтобы полностью отключить рассылку писем, задайте `MAIL_DISPATCH_ENABLED=false`.

## Безопасность

- Форма входа: `POST /login` (`username`, `password`), успешный вход перенаправляет на `/calendar`, ошибка — на `/login?error`.
- Выход: `POST /logout`, после него — `/login?logout`.
- Публичные маршруты: `/login`, `/registration`, статика (`/css/**`, `/js/**`, `/images/**`), `/error`, Swagger UI и `/v3/api-docs/**`.
- Остальные страницы и API требуют аутентификации:
  - для `/api/**` возвращается JSON с кодом `401` (или `403` при недостатке прав);
  - для остальных путей неавторизованный запрос перенаправляется на `/login`.
- Пароли хэшируются BCrypt. Пользователю назначается роль `ROLE_USER`.
- CSRF-защита отключена, поэтому запросы к API с изменением состояния достаточно выполнять с cookie сессии `JSESSIONID`.

## REST API

Полная интерактивная документация доступна в Swagger UI: `/swagger-ui.html`, спецификация — `/v3/api-docs` (JSON) и `/v3/api-docs.yaml`.

Аутентификация в API — сессионная: выполните вход через форму, сохраните cookie `JSESSIONID` и передавайте её в последующих запросах.

### Эндпоинты

| Метод | Путь | Описание | Успешный ответ |
|-------|------|----------|----------------|
| `GET` | `/api/auth/me` | Текущий пользователь | `200` `UserResponse` |
| `GET` | `/api/events` | Список событий; необязательные параметры `title`, `from`, `to` (ISO date-time) | `200` список `EventResponse` |
| `GET` | `/api/events/{id}` | Событие по id | `200` `EventResponse` |
| `POST` | `/api/events` | Создать событие (и автоматическое напоминание) | `201` `EventResponse` |
| `PUT` | `/api/events/{id}` | Обновить событие | `200` `EventResponse` |
| `DELETE` | `/api/events/{id}` | Удалить событие вместе с напоминаниями | `204` |
| `GET` | `/api/events/{eventId}/reminders` | Напоминания события | `200` список `ReminderResponse` |
| `POST` | `/api/events/{eventId}/reminders` | Создать напоминание | `201` `ReminderResponse` |
| `PUT` | `/api/events/{eventId}/reminders/{reminderId}` | Обновить напоминание (сбросить статусы уведомлений) | `200` `ReminderResponse` |
| `DELETE` | `/api/events/{eventId}/reminders/{reminderId}` | Удалить напоминание | `204` |
| `GET` | `/api/notifications/pending` | Наступившие непоказанные напоминания текущего пользователя | `200` список `PendingNotificationResponse` |
| `POST` | `/api/notifications/{id}/ack` | Подтвердить показ браузерного уведомления | `204` |

### Валидация

- `EventRequest`: `title` — обязателен, до 200 символов; `description` — до 2000 символов; `eventDateTime` — обязателен, формат `yyyy-MM-dd'T'HH:mm`.
- `ReminderRequest`: `remindAt` — обязателен, формат `yyyy-MM-dd'T'HH:mm`; `message` — обязателен, до 500 символов.
- `RegistrationRequest`: `username` — 3–50 символов, латиница/цифры/`_`; `email` — корректный email до 255 символов; `password` — 8–72 символа.
- Для `GET /api/events` параметры `from` и `to` передаются в ISO-формате (например, `2026-12-15T09:00:00`); если `from` позже `to`, возвращается `400`.
- Идентификаторы в путях должны быть ≥ 1.

### Примеры запросов

Создать событие:

```http
POST /api/events
Content-Type: application/json

{
  "title": "Встреча с командой",
  "description": "Обсудить план на неделю",
  "eventDateTime": "2026-12-20T10:00"
}
```

Создать напоминание:

```http
POST /api/events/1/reminders
Content-Type: application/json

{
  "remindAt": "2026-12-20T09:30",
  "message": "Встреча через 30 минут"
}
```

Пример ответа `EventResponse`:

```json
{
  "id": 1,
  "title": "Встреча с командой",
  "description": "Обсудить план на неделю",
  "eventDateTime": "2026-12-20T10:00:00",
  "createdAt": "2026-12-17T12:00:00",
  "updatedAt": "2026-12-17T12:00:00"
}
```

Пример ответа `ReminderResponse`:

```json
{
  "id": 1,
  "eventId": 1,
  "remindAt": "2026-12-20T09:30:00",
  "message": "Встреча через 30 минут",
  "emailSent": false,
  "browserNotified": false,
  "createdAt": "2026-12-17T12:00:00"
}
```

Пример ответа `PendingNotificationResponse`:

```json
{
  "reminderId": 1,
  "eventId": 1,
  "eventTitle": "Встреча с командой",
  "eventDateTime": "2026-12-20T10:00:00",
  "message": "Встреча через 30 минут",
  "remindAt": "2026-12-20T09:30:00"
}
```

### Формат ошибок

Ошибки API возвращаются в едином виде:

```json
{
  "timestamp": "2026-12-17T12:00:00",
  "status": 404,
  "error": "Not Found",
  "message": "Событие не найдено",
  "path": "/api/events/42"
}
```

| Код | Когда возникает |
|-----|-----------------|
| `400` | ошибки валидации запроса, некорректный диапазон дат, неверный тип параметра или формат тела |
| `401` | запрос к `/api/**` без аутентификации |
| `403` | доступ запрещён |
| `404` | событие/напоминание не найдено или принадлежит другому пользователю |
| `409` | конфликт при регистрации (логин или email уже заняты) |
| `500` | непредвиденная ошибка |

## Веб-интерфейс

| Метод | Путь | Описание |
|-------|------|----------|
| `GET` | `/login` | Страница входа |
| `POST` | `/login` | Аутентификация (форма) |
| `POST` | `/logout` | Выход |
| `GET` | `/registration` | Форма регистрации |
| `POST` | `/registration` | Регистрация пользователя |
| `GET` | `/calendar` | Календарь; параметры: `title`, `from`, `to`, `eventId`, `editEventId`, `editReminderId` |
| `POST` | `/calendar/events` | Создать событие |
| `POST` | `/calendar/events/{id}` | Обновить событие |
| `POST` | `/calendar/events/{id}/delete` | Удалить событие |
| `POST` | `/calendar/events/{eventId}/reminders` | Создать напоминание |
| `POST` | `/calendar/events/{eventId}/reminders/{reminderId}` | Обновить напоминание |
| `POST` | `/calendar/events/{eventId}/reminders/{reminderId}/delete` | Удалить напоминание |
| `POST` | `/calendar/timezone` | Сохранить часовой пояс пользователя |

## Как работают уведомления

1. **Создание.** При создании события автоматически создаётся напоминание на `eventDateTime` с текстом-названием события. Пользователь может добавить и другие напоминания.
2. **Наступление времени.** Момент считается наступившим, если `remindAt`, интерпретированный в часовом поясе пользователя (`users.timezone`), не позже текущего UTC-времени.
3. **Email.** `ReminderNotificationScheduler` с задержкой 10 секунд (первый запуск тоже через 10 секунд) выбирает напоминания с `email_sent = false`, фильтрует наступившие и вызывает `MailService.sendReminderEmail`. Отправка асинхронная; после успешной отправки выставляется `email_sent = true`. Отключается свойством `app.mail.dispatch.enabled=false` (`MAIL_DISPATCH_ENABLED=false`).
4. **Браузер.** `static/js/notifications.js` раз в 10 секунд запрашивает `/api/notifications/pending`. Для каждого элемента показывается системное уведомление (если пользователь нажал «Включить уведомления в браузере» и дал разрешение) и toast на странице, после чего вызывается `/api/notifications/{id}/ack`, который выставляет `browser_notified = true`. Браузерные уведомления работают, пока открыта вкладка с календарём.
5. **Повторное срабатывание.** При редактировании напоминания флаги `email_sent` и `browser_notified` сбрасываются в `false`, поэтому обновлённое напоминание снова отправляется и показывается.

## Тесты

Проект содержит два набора тестов:

- **Модульные тесты сервисов** (`src/test/java/.../service`) — JUnit 5 + Mockito: `EventServiceTest`, `ReminderServiceTest`, `UserServiceTest`, `NotificationServiceTest`, `MailServiceTest`, `ReminderNotificationSchedulerTest`.
- **API-тесты** (`src/test/java/.../api`) — `@SpringBootTest(RANDOM_PORT)` + Rest Assured: `AuthApiTest`, `EventApiTest`, `ReminderApiTest`, `NotificationApiTest`, `IsolationApiTest`, `OpenApiApiTest`. Тесты проверяют CRUD, валидацию, изоляцию данных между пользователями, уведомления, смену часового пояса, доступность Swagger UI и OpenAPI.

API-тесты используют основную конфигурацию `application.yaml`, поэтому перед запуском должен быть поднят PostgreSQL на `localhost:5434` и заданы переменные из `.env`:

```bash
docker compose up -d db
```

```powershell
.\mvnw.cmd test
```

```bash
./mvnw test
```

В тестовом профиле (`src/test/resources/application.properties`) отключён планировщик рассылки писем (`app.mail.dispatch.enabled=false`) и вывод SQL. Тестовая JVM запускается в часовом поясе UTC (настроено в `maven-surefire-plugin`). API-тесты создают пользователей с уникальными именами и удаляют их после каждого теста.

## Структура проекта

```
CalendarReminder/
.env.example                  # пример переменных окружения
Dockerfile                    # сборка образа приложения (Maven → JRE 21)
docker-compose.yaml           # PostgreSQL + приложение
pom.xml
    src/
        main/
            java/ru/Knyazev/NauJava/
                NauJavaApplication.java
                config/           # SecurityConfig, TimeConfig
                controller/       # REST и MVC контроллеры
                dto/              # request/response DTO и DtoMapper
                entity/           # User, Event, Reminder
                exception/        # исключения и GlobalExceptionHandler
                repository/       # Spring Data JPA репозитории
                security/         # CustomUserDetailsService
                service/          # бизнес-логика, почта, планировщик
            resources/
                application.yaml
                liquibase/        # XML-миграции
                static/           # app.css, ui.js, notifications.js
                templates/        # calendar.html, login.html, registration.html
        test/
            java/ru/Knyazev/NauJava/
                api/              # Rest Assured API-тесты
                service/          # модульные тесты сервисов
            resources/application.properties
```

## Известные особенности

- CSRF-защита отключена (`SecurityConfig`), так как API рассчитан на сессионную аутентификацию без CSRF-токенов; при развитии проекта стоит включить её для форм.
- Автоматическое напоминание создаётся только в момент создания события; при последующем изменении даты события время уже созданного напоминания не сдвигается — его нужно поправить вручную.
- Браузерные уведомления приходят только при открытой вкладке календаря (используется периодический опрос сервера).
- Если SMTP-сервер недоступен, планировщик будет повторять попытку отправки каждые 10 секунд и писать ошибки в лог.
