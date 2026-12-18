# Система управления отелем (посуточное бронирование)

Учебный проект по курсу «Программирование на Kotlin» (выполнен на Java 17 + Spring Boot 3).
REST API для небольшого отеля: номера, гости, бронирование по датам заезда и выезда, дополнительные услуги,
оплаты, график уборки, отзывы и отчёты.

## Возможности

| Область | Что умеет система |
|---|---|
| **Номера** | категории с ценой за ночь и вместимостью, статусы номера (свободен / занят / требует уборки / ремонт), поиск свободных номеров на даты |
| **Гости** | карточка клиента (ФИО, паспорт, контакты, дата рождения), поиск по фамилии, история бронирований |
| **Бронирование** | посуточная бронь с датой заезда и выезда, проверка пересечений, жизненный цикл `PENDING → CONFIRMED → CHECKED_IN → CHECKED_OUT` (или `CANCELLED`) |
| **Ценообразование** | расчёт стоимости с детализацией: наценка выходного дня +20%, скидка за проживание от 7 ночей −10%, программа лояльности (SILVER −5%, GOLD −10%) |
| **Доп. услуги** | завтрак, парковка, трансфер, поздний выезд; оплата разово или за каждую ночь |
| **Оплаты** | частичные оплаты, контроль остатка, выезд возможен только после полной оплаты |
| **График уборки** | автоматическая уборка после выезда, генерация ежедневного графика, автоматическое распределение задач между горничными по нагрузке, «мои задачи» для горничной |
| **Отзывы** | оценка 1–5 после выезда, средний рейтинг |
| **Отчёты** | сводка на день (заезды, выезды, проживающие, грязные номера), загрузка отеля по дням, выручка за период |
| **Безопасность** | роли ADMIN / RECEPTIONIST / HOUSEKEEPER, BCrypt, вход JSON-запросом (сессия) или HTTP Basic, ограничение одной сессии на пользователя, управление пользователями, просмотр и завершение сессий |

## Технологии

Java 17, Spring Boot 3.5, Spring Web, Spring Data JPA (Hibernate), Spring Security, Bean Validation,
PostgreSQL / H2, JUnit 5, Mockito, AssertJ, MockMvc.

## Соответствие практическим работам

| Практика | Где смотреть |
|---|---|
| **1. Проект и базовые классы** | `pom.xml`, пакеты `model.entity`, `model.enums`, `model.value`, интерфейс `service/CrudService` |
| **2. Spring Data JPA** | `application-*.yml`, Entity-классы, `repository/*` (наследники `JpaRepository`, JPQL-запросы) |
| **3. REST API** | `controller/*`, DTO в `dto/*`, обработка ошибок в `exception/GlobalExceptionHandler` |
| **4. Аутентификация и авторизация** | `config/SecurityConfig`, `service/UserService` (`UserDetailsService`), `controller/AuthController`, `dto/LoginRequest` |
| **5. Тестирование** | `src/test/java`: unit-тесты (JUnit 5 + Mockito), `@DataJpaTest`, интеграционные `@SpringBootTest` + MockMvc |

## Структура проекта

```
src/main/java/ru/etu/hotel
├── HotelManagementApplication.java
├── config/          SecurityConfig, TimeConfig (Clock), DataInitializer (демо-данные)
├── controller/      REST-контроллеры (AbstractCrudController + наследники)
├── dto/             запросы и ответы API (Java records)
├── exception/       NotFoundException, BusinessRuleException, GlobalExceptionHandler
├── model/
│   ├── entity/      BaseEntity, Person, Guest, Employee, Room, RoomCategory, Booking,
│   │                BookingExtra, HotelExtra, Payment, Review, CleaningTask, AppUser
│   ├── enums/       BookingStatus, RoomStatus, CleaningType, ChargeType, LoyaltyLevel, Role...
│   └── value/       StayPeriod — период проживания (value object)
├── repository/      Spring Data JPA репозитории
└── service/         бизнес-логика (CrudService, AbstractCrudService + наследники, BookingService,
    └── pricing/     CleaningScheduleService, ReportService...) и правила ценообразования
```

## Модель данных

```mermaid
erDiagram
    ROOM_CATEGORY ||--o{ ROOM : "содержит"
    ROOM ||--o{ BOOKING : "бронируется"
    GUEST ||--o{ BOOKING : "оформляет"
    BOOKING ||--o{ BOOKING_EXTRA : "доп. услуги"
    HOTEL_EXTRA ||--o{ BOOKING_EXTRA : ""
    BOOKING ||--o{ PAYMENT : "оплаты"
    BOOKING ||--o| REVIEW : "отзыв"
    ROOM ||--o{ CLEANING_TASK : "уборки"
    EMPLOYEE ||--o{ CLEANING_TASK : "выполняет"
    EMPLOYEE |o--o{ APP_USER : "учётная запись"

    BOOKING {
        date check_in_date
        date check_out_date
        int guests_count
        string status
        decimal accommodation_price
    }
    CLEANING_TASK {
        date scheduled_date
        string type
        string status
    }
```

## Принципы ООП в проекте

- **Инкапсуляция.** Сущности сами защищают свои правила: статус брони меняется только методами
  `confirm()`, `checkIn()`, `checkOut()`, `cancel()`; оплату больше остатка принять нельзя;
  коллекции оплат и услуг наружу отдаются только для чтения; `StayPeriod` неизменяем и проверяет даты.
- **Наследование.** `BaseEntity → Person → Guest / Employee`; `AbstractCrudService` и `AbstractCrudController`
  реализуют типовой CRUD один раз для гостей, номеров, категорий, услуг и сотрудников;
  `PercentagePriceRule` — общий шаблон процентных правил цены.
- **Полиморфизм.** Интерфейс `PriceRule` и его реализации (`WeekendSurchargeRule`, `LongStayDiscountRule`,
  `LoyaltyDiscountRule`) — `PricingService` работает со списком правил, не зная их конкретных типов;
  `ChargeType.ONCE / PER_NIGHT` по-разному считают стоимость услуги; `Person.getDisplayName()`
  переопределяется в наследниках.
- **Абстракция.** Контроллеры справочников зависят от интерфейса `CrudService`, сервисы — от интерфейсов-репозиториев;
  текущее время приходит через `Clock`, поэтому бизнес-логику легко тестировать.
- Использованы паттерны «Стратегия» (правила цены), «Шаблонный метод» (`PercentagePriceRule`,
  `AbstractCrudService`), конечный автомат статусов (`BookingStatus.canTransitionTo`).

## Запуск

Нужны JDK 17+ и Maven 3.9+ (или просто откройте проект в IntelliJ IDEA — Maven встроен).

```bash
# с встроенной базой H2 (ничего устанавливать не нужно)
mvn spring-boot:run

# с PostgreSQL
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Параметры подключения к PostgreSQL задаются переменными окружения `DB_HOST`, `DB_PORT`, `DB_NAME`,
`DB_USER`, `DB_PASSWORD` (по умолчанию `localhost:5432/hotel`, пользователь и пароль `hotel`).

Приложение запускается на http://localhost:8081 (порт задаётся в `application.yml`).

При первом запуске база заполняется демо-данными (8 номеров, 4 сотрудника, 3 гостя, 3 брони, услуги).

### Пользователи и роли

| Логин | Пароль | Роль | Доступ |
|---|---|---|---|
| `admin` | `admin123` | ADMIN | всё, включая номера, сотрудников, отчёты, пользователей и сессии |
| `reception` | `reception123` | RECEPTIONIST | гости, бронирования, оплаты, график уборки |
| `maid` | `maid123` | HOUSEKEEPER | просмотр графика уборки, начало и завершение уборки |

Без авторизации доступен просмотр номеров, категорий, услуг и отзывов.

Вход: `POST /api/auth/login` с JSON `{"username": "admin", "password": "admin123"}` — сервер создаёт сессию
(cookie `JSESSIONID`), Postman и IDEA подставляют её в следующие запросы сами.
Также можно передавать HTTP Basic в каждом запросе. Выход: `POST /api/auth/logout`.
Готовые примеры запросов — в файле `http/requests.http`.

## API

| Метод | Адрес | Описание |
|---|---|---|
| GET | `/api/rooms`, `/api/rooms/{id}` | номера |
| GET | `/api/rooms/available?checkIn=&checkOut=&guests=` | свободные номера на даты |
| GET | `/api/rooms/by-status?status=DIRTY` | номера по статусу |
| POST/PUT/DELETE | `/api/rooms`, `/api/rooms/{id}` | управление номерами (ADMIN) |
| POST | `/api/rooms/{id}/maintenance/start`, `/finish` | ремонт номера |
| GET | `/api/rooms/{id}/reviews` | отзывы о номере |
| CRUD | `/api/room-categories` | категории номеров |
| CRUD | `/api/extras`, GET `/api/extras/active` | дополнительные услуги |
| CRUD | `/api/guests`, GET `/api/guests/search?lastName=` | гости |
| GET | `/api/guests/{id}/bookings` | история бронирований гостя |
| GET | `/api/bookings?status=&guestId=` | бронирования |
| GET | `/api/bookings/quote?roomId=&guestId=&checkIn=&checkOut=` | расчёт стоимости с детализацией |
| POST/PUT/DELETE | `/api/bookings`, `/api/bookings/{id}` | создать / изменить / удалить бронь |
| POST | `/api/bookings/{id}/confirm`, `/cancel`, `/check-in`, `/check-out` | жизненный цикл брони |
| POST | `/api/bookings/{id}/extras` | добавить услугу |
| POST | `/api/bookings/{id}/payments` | принять оплату |
| POST | `/api/bookings/{id}/review` | оставить отзыв |
| GET | `/api/reviews`, `/api/reviews/{id}` | отзывы |
| DELETE | `/api/reviews/{id}` | удалить отзыв (ADMIN) |
| CRUD | `/api/employees` | сотрудники (ADMIN) |
| GET | `/api/cleaning-tasks?date=` | график уборки на день |
| GET | `/api/cleaning-tasks/my`, `/employee/{id}`, `/workload` | задачи горничной, нагрузка |
| POST | `/api/cleaning-tasks`, `/api/cleaning-tasks/generate?date=` | создать задачу / сформировать график |
| POST | `/api/cleaning-tasks/{id}/assign`, `/start`, `/complete`, `/cancel` | работа с задачей |
| GET | `/api/reports/daily`, `/occupancy?from=&to=`, `/revenue?from=&to=` | отчёты (ADMIN) |
| POST | `/api/auth/login`, `/api/auth/logout` | вход и выход |
| GET | `/api/auth/me` | текущий пользователь и сессия |
| CRUD | `/api/auth/users`, `/api/auth/users/{id}` | пользователи (ADMIN) |
| GET/DELETE | `/api/auth/sessions`, `/api/auth/sessions/{username}` | активные сессии (ADMIN) |

Ошибки возвращаются в едином формате:

```json
{ "timestamp": "...", "status": 409, "error": "Conflict", "message": "Номер 101 уже забронирован на даты 2027-10-10 — 2027-10-14" }
```

## Тесты

```bash
mvn test
```

| Вид | Классы |
|---|---|
| Unit-тесты доменной модели | `StayPeriodTest`, `BookingTest`, `GuestAndCleaningTaskTest` |
| Unit-тесты сервисов (Mockito) | `BookingServiceTest`, `CleaningScheduleServiceTest`, `PricingServiceTest`, `UserServiceTest`, `GuestServiceTest`, `RoomServiceTest`, `CatalogServicesTest`, `ReviewServiceTest`, `ReportServiceTest` |
| Тесты репозиториев (`@DataJpaTest`) | `BookingRepositoryTest`, `GuestRepositoryTest`, `CatalogRepositoriesTest`, `StayDataRepositoriesTest` |
| Интеграционные (`@SpringBootTest` + MockMvc) | `RoomControllerIntegrationTest`, `BookingFlowIntegrationTest`, `ReportControllerIntegrationTest`, `AuthIntegrationTest`, `CatalogControllersIntegrationTest`, `CleaningAndReviewIntegrationTest` |

## Загрузка в GitHub

```bash
git init
git add .
git commit -m "Hotel management system"
git branch -M main
git remote add origin https://github.com/<ваш-логин>/hotel-management.git
git push -u origin main
```
