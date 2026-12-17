# CineBox — платформа для просмотра фильмов и сериалов

Учебный проект по дисциплине «Объектно-ориентированное программирование на Java».
Desktop-приложение на **Java 21 + Swing + JDBC + PostgreSQL**, сборка **Maven**.

## Возможности

| Кто | Что может |
|-----|-----------|
| Все | регистрация и вход (пароль хранится как хеш PBKDF2 с солью), поиск по названию и описанию, фильтр по жанру, избранное, отзывы с оценкой 1–10, средний рейтинг |
| Зритель | оформление подписки: **Базовый** (только фильмы) или **Премиум** (фильмы и сериалы) на 30 дней; просмотр в плеере с сохранением прогресса |
| Администратор | добавление, изменение и удаление фильмов и сериалов, жанры, постеры, добавление серий; просмотр без подписки |

Первый зарегистрированный пользователь становится администратором.

## Запуск

1. Создайте базу и таблицы (Windows, PowerShell, из папки проекта; номер версии PostgreSQL замените на свой):
   ```powershell
   $pg = "C:\Program Files\PostgreSQL\19\bin"
   $env:PGCLIENTENCODING = "UTF8"
   & "$pg\createdb.exe" -U postgres cinebox
   & "$pg\psql.exe" -U postgres -d cinebox -f schema.sql
   & "$pg\psql.exe" -U postgres -d cinebox -f demo_data.sql   # необязательно: ещё фильмы и серии
   ```
2. Скопируйте `db.properties.example` в `db.properties` и впишите пароль PostgreSQL.
3. IntelliJ IDEA: File → Open → папка проекта → Load Maven Project.
4. Откройте `src/main/java/kz/cinebox/ui/Main.java` и нажмите ▶.

Постеры: положите картинки (jpg/png) в папку `posters/` внутри проекта и выберите их кнопкой «Выбрать…» при редактировании.

## Архитектура

```
ui  ──►  service  ──►  repository (интерфейсы)  ◄──  Jdbc*Repository  ──►  PostgreSQL
 │          │                  │
 └──────────┴──────► model ◄───┘
```

| Пакет | Назначение |
|-------|-----------|
| `model` | предметная область: `Content` (абстрактный, sealed) → `Movie`, `Series`; `Episode`; интерфейс `Playable`; `User` (абстрактный) → `Admin`, `Viewer`; `Plan`, `Subscription`, `Review`, `Role`, `ContentType` |
| `repository` | интерфейсы хранилищ (`ContentRepository`, `UserRepository`, `ActivityRepository`, `SubscriptionRepository`), их JDBC-реализации, класс `Db` (соединение, PreparedStatement, транзакции), `DataException` |
| `service` | бизнес-логика и проверки: `AuthService`, `CatalogService`, `ActivityService`, `SubscriptionService`, `Passwords`, `AccessDeniedException` |
| `util` | `TaskRunner` — пул фоновых потоков |
| `ui` | окна Swing: `LoginDialog`, `MainFrame`, `DetailsPanel`, `ContentDialog`, `SubscriptionDialog`, `PlayerDialog`; `AppContext` собирает все зависимости |

## Где в коде принципы ООП

| Принцип | Пример |
|---------|--------|
| Инкапсуляция | закрытые поля и проверки в конструкторах `Content`, `Movie`, `Episode`; `getGenres()` возвращает неизменяемый список |
| Наследование | `Movie`, `Series` extends `Content`; `Admin`, `Viewer` extends `User`; окна extends `JFrame`/`JDialog` |
| Абстракция | абстрактные классы `Content`, `User`; интерфейсы `Playable` и репозиториев |
| Полиморфизм | `getType()`, `getDetails()`, `canManageCatalog()`, `needsSubscription()`, `Plan.allows()`; `switch` по sealed-типам |
| Композиция | `Content` владеет списком жанров; `MainFrame` состоит из `DetailsPanel` и таблицы |
| Агрегация | сервисы получают репозитории снаружи и не управляют их жизнью |
| Ассоциация | `Episode` → сериал через сезон; `Subscription` → `Plan` |
| Зависимость | `JdbcContentRepository` использует `Db` |

**SOLID:** S — каждый класс отвечает за одно (окно, сервис, хранилище); O — новый тариф добавляется новым значением `Plan` без изменения сервиса; L — `Movie` и `Episode` взаимозаменяемы как `Playable`; I — отдельные небольшие интерфейсы репозиториев; D — сервисы зависят от интерфейсов, реализация выбирается в `AppContext`.

**Паттерны:** Repository, Factory Method (`User.of`), Strategy (`Plan.allows`), Dependency Injection через конструктор, Composition Root (`AppContext`), Observer (слушатели событий Swing).

**Многопоточность:** запросы к БД и загрузка постеров идут в пуле потоков `TaskRunner` (ExecutorService), результат возвращается в поток интерфейса через `SwingUtilities.invokeLater`; плеер работает на `javax.swing.Timer`; счётчик задач — `AtomicInteger`.

**Исключения:** `try-catch`, `try-with-resources` для JDBC, `throw` в проверках, `throws` в `Db.fromFile`, собственные `DataException` и `AccessDeniedException`, откат транзакции при ошибке.

**Коллекции:** `List`, `Set`, `Map`, `ArrayList`, `HashSet`, `TreeSet`, `ConcurrentHashMap`, Stream API.

## Тесты

В IntelliJ: правый клик по `src/test/java` → Run 'All Tests'. Или `mvn test`.

| Класс | Что проверяет |
|-------|---------------|
| `ModelTest` | проверку данных, наследование, полиморфизм, правила тарифов и сроки подписки |
| `AuthServiceTest` | хеширование паролей, регистрацию, вход, роль первого пользователя |
| `CatalogServiceTest` | CRUD, поиск, жанры, серии, запрет изменений для зрителя |
| `ActivityServiceTest` | избранное, отзывы, прогресс просмотра |
| `SubscriptionServiceTest` | доступ по тарифам, истечение и продление подписки |
| `TaskRunnerTest` | фоновые потоки, 100 параллельных задач, передачу ошибок |
| `JdbcIntegrationTest` | подключение к PostgreSQL, CRUD через JDBC, каскадное удаление, ограничения CHECK/UNIQUE, параллельные запросы |

Сервисы тестируются на хранилищах в памяти (`src/test/java/kz/cinebox/fake`), поэтому эти тесты не требуют базы. `JdbcIntegrationTest` работает с настоящей БД из `db.properties` и удаляет за собой всё созданное; если базы нет, тесты пропускаются.

## База данных

`schema.sql` — 12 таблиц: `users`, `subscriptions`, `content`, `movies`, `series`, `seasons`, `episodes`, `genres`, `content_genres`, `favorites`, `reviews`, `watch_history`. Связи через внешние ключи с `ON DELETE CASCADE`, ограничения `CHECK` и `UNIQUE`.
