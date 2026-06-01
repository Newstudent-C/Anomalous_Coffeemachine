# ☕ Anomalous Coffee Machine

> SCP-inspired anomalous vending machine web application. Discover 100 real-world substances with surprising facts through a gamified experience.

![Java](https://img.shields.io/badge/Java-17+-orange?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-brightgreen?style=flat-square)
![Tests](https://img.shields.io/badge/Tests-51%2F51%20passing-success?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)

---

## 📋 Зміст

- [Огляд проєкту](#-огляд-проєкту)
- [Технології](#-технології)
- [Швидкий старт](#-швидкий-старт)
- [Архітектура](#-архітектура)
- [API документація](#-api-документація)
- [База даних](#-база-даних)
- [Тестування](#-тестування)
- [Конфігурація](#-конфігурація)
- [Розробка](#-розробка)
- [Troubleshooting](#-troubleshooting)

---

## 🎯 Огляд проєкту

**Anomalous Coffee Machine** — full-stack веб-додаток, де користувачі:
- Вводять назви речовин через віртуальну українську клавіатуру
- Відкривають цікаві факти про 100 повсякденних рідин
- Збирають досягнення (10 achievements)
- Переглядають свою колекцію в інтерактивному альманасі

### Ключові особливості

- 🔐 **Session-based авторизація** (Spring Security + BCrypt)
- 🎮 **Gamification** — досягнення, підказки, прогрес-бар
- 🎨 **Анімації** — brewing overlay, cup dispenser, achievement toasts
- 🔊 **10 звукових ефектів** — клавіатура, наливання, відкриття
- 👨‍💼 **Адмін-панель** — статистика користувачів, рейтинги
- 🛡️ **Anti-cheat** — API не повертає назви речовин
- 📚 **Swagger UI** — автогенерована документація API
- ✅ **51 тест** — 40 unit + 11 integration (100% pass rate)

---

## 🛠 Технології

### Backend
- **Java 17+** — мова програмування
- **Spring Boot 3.2.5** — фреймворк
  - Spring Web — REST API
  - Spring Data JPA — ORM
  - Spring Security — авторизація
- **Hibernate 6.4.4** — JPA implementation
- **H2 Database** — file-based persistence (fallback з PostgreSQL)
- **Lombok** — зменшення boilerplate коду
- **Springdoc OpenAPI 2.3.0** — Swagger документація
- **Maven** — build tool

### Frontend
- **Vanilla JavaScript (ES6+)** — без фреймворків
- **HTML5 + CSS3** — responsive UI
- **Fetch API** — HTTP запити

### Testing
- **JUnit 5** — test framework
- **Mockito** — mocking для unit тестів
- **Spring Boot Test** — integration тестування
- **MockMvc** — тестування REST API

---

## 🚀 Швидкий старт

### Вимоги

- **Java 17+** ([завантажити](https://adoptium.net/))
- **Maven 3.6+** ([завантажити](https://maven.apache.org/download.cgi))
- **Git** ([завантажити](https://git-scm.com/downloads))

### Встановлення

```bash
# 1. Клонувати репозиторій
git clone <repository-url>
cd Aunomalous_Coffeemachine

# 2. Запустити додаток
mvn spring-boot:run

# 3. Відкрити в браузері
# Головна сторінка: http://localhost:8080
# Адмін-панель: http://localhost:8080/admin.html
# Swagger UI: http://localhost:8080/swagger-ui/index.html
```

### Дефолтні облікові записи

| Роль | Username | Password |
|------|----------|----------|
| Admin | `admin` | `admin123` |
| User | *(створити через реєстрацію)* | - |

---

## 🏗 Архітектура

### Структура проєкту

```
src/
├── main/
│   ├── java/com/coffee/anomaly/
│   │   ├── AnomalousCoffeeMachineApplication.java  # Entry point
│   │   ├── DataInitializer.java                    # Завантаження даних при старті
│   │   ├── config/
│   │   │   ├── SecurityConfig.java                 # Spring Security конфігурація
│   │   │   └── OpenApiConfig.java                  # Swagger metadata
│   │   ├── entity/
│   │   │   ├── User.java                           # Користувач (id, username, password, role)
│   │   │   ├── Liquid.java                         # Речовина (100 items)
│   │   │   └── Discovery.java                      # Відкриття (User ↔ Liquid)
│   │   ├── repository/
│   │   │   ├── UserRepository.java
│   │   │   ├── LiquidRepository.java               # Custom JPQL: searchByAlias
│   │   │   └── DiscoveryRepository.java            # Aggregation queries
│   │   └── controller/
│   │       ├── AuthController.java                 # /api/auth/* (register, login)
│   │       ├── MachineController.java              # /api/machine/* (pour, liquids)
│   │       ├── UserController.java                 # /api/user/me/* (inventory, achievements)
│   │       ├── AdminController.java                # /api/admin/* (stats)
│   │       └── GlobalExceptionHandler.java         # Centralized error handling
│   └── resources/
│       ├── application.properties                  # H2 file-based config
│       ├── application-dev.properties              # H2 in-memory для тестів
│       ├── data/substances_db.json                 # 100 речовин
│       └── static/
│           ├── index.html                          # Головна сторінка
│           ├── admin.html                          # Адмін-панель
│           ├── style.css                           # Стилі + анімації
│           ├── app.js                              # Вся логіка фронтенду
│           └── *.mp3, *.ogg                        # 10 звуків
└── test/
    └── java/com/coffee/anomaly/
        ├── IntegrationTests.java                   # 11 integration тестів
        ├── controller/
        │   ├── MachineControllerTest.java          # 10 unit тестів
        │   └── AuthControllerTest.java             # 11 unit тестів
        ├── repository/
        │   └── LiquidRepositoryTest.java           # 10 unit тестів
        └── DataInitializerTest.java                # 9 unit тестів
```

### Діаграма бази даних (ER)

```
┌─────────────────┐         ┌──────────────────┐         ┌─────────────────┐
│      User       │         │    Discovery     │         │     Liquid      │
├─────────────────┤         ├──────────────────┤         ├─────────────────┤
│ id (PK)         │◄───────┤ id (PK)          │────────►│ id (PK)         │
│ username        │         │ user_id (FK)     │         │ code            │
│ password        │         │ liquid_id (FK)   │         │ name            │
│ role            │         │ discovered_at    │         │ category        │
└─────────────────┘         └──────────────────┘         │ fact            │
                            UNIQUE(user_id, liquid_id)   │ hint            │
                                                          │ aliases         │
                                                          └─────────────────┘
```

### Потік даних (Pour Request)

```
User Input (Frontend)
    ↓
POST /api/machine/pour {"name": "Кава"}
    ↓
MachineController.pour()
    ↓
1. getCurrentUsername() → SecurityContext
2. userRepository.findByUsername()
3. liquidRepository.findByNameIgnoreCase() → якщо не знайдено
4. liquidRepository.searchByAlias() → токенізований пошук
5. discoveryRepository.existsByUserAndLiquid() → перевірка дубліката
6. discoveryRepository.save() + flush() → збереження
7. discoveryRepository.countByUser() → підрахунок для досягнень
8. checkAchievements() → перевірка порогів (1, 10, 25, 50, 100, 20×category)
    ↓
Response: {name, category, fact, alreadyKnown, newAchievements[]}
    ↓
Frontend: showBrewing() → звуки → achievement toast
```

---

## 📡 API документація

### Swagger UI
Відкрий **http://localhost:8080/swagger-ui/index.html** для інтерактивної документації.

### Основні endpoints

#### Авторизація
```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "testuser",
  "password": "password123"
}
```

```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "testuser",
  "password": "password123"
}
```

#### Гра
```http
POST /api/machine/pour
Content-Type: application/json
Cookie: JSESSIONID=...

{
  "name": "Кава"
}

Response:
{
  "name": "Кава",
  "category": "Напої",
  "fact": "Кава — другий найпопулярніший напій у світі після води",
  "alreadyKnown": false,
  "newAchievements": ["Перший ковток"]
}
```

```http
GET /api/machine/liquids
Cookie: JSESSIONID=...

Response: [
  {
    "id": 1,
    "category": "Напої",
    "hint": "Ранковий напій"
    // "name" відсутнє (anti-cheat)
  }
]
```

#### Користувач
```http
GET /api/user/me/inventory
Cookie: JSESSIONID=...

Response: [
  {
    "id": 1,
    "name": "Кава",
    "category": "Напої",
    "fact": "...",
    "discoveredAt": "2026-05-21T20:30:00"
  }
]
```

```http
GET /api/user/me/achievements
Cookie: JSESSIONID=...

Response: [
  {
    "name": "Перший ковток",
    "description": "Відкрити 1 речовину",
    "unlocked": true
  },
  {
    "name": "Дегустатор",
    "description": "Відкрити 10 речовин",
    "unlocked": false
  }
]
```

#### Адмін (потрібна роль ADMIN)
```http
GET /api/admin/stats
Cookie: JSESSIONID=...

Response:
{
  "totalUsers": 5,
  "totalLiquids": 100,
  "users": [
    {"username": "user1", "discoveries": 42},
    {"username": "user2", "discoveries": 15}
  ]
}
```

---

## 💾 База даних

### H2 File-based (поточна конфігурація)

**Файл БД:** `./data/coffeedb.mv.db`

**Переваги:**
- Не потребує встановлення PostgreSQL
- Дані зберігаються між рестартами
- Ідеально для розробки/демо

**Скидання БД:**
```bash
# Видалити файл БД
rm -rf data/

# Перезапустити додаток
mvn spring-boot:run
```

### Міграція на PostgreSQL (опціонально)

1. Встановити PostgreSQL 14+
2. Створити БД:
```sql
CREATE DATABASE coffeedb;
CREATE USER coffee_admin WITH PASSWORD 'coffee123';
GRANT ALL PRIVILEGES ON DATABASE coffeedb TO coffee_admin;
```

3. Змінити `application.properties`:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/coffeedb
spring.datasource.username=coffee_admin
spring.datasource.password=coffee123
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
```

### Структура даних

**100 речовин** (`substances_db.json`):
- **5 категорій** × 20 кожна:
  - Напої (Кава, Чай, Молоко, Вино...)
  - Їжа (Мед, Олія, Сметана...)
  - Природні рідини (Дощ, Роса, Сік дерева...)
  - Рідини тіла (Кров, Сльози, Слина...)
  - Хімічні речовини (Спирт, Оцет, Бензин, Ртуть...)

**Формат запису:**
```json
{
  "code": 1,
  "name": "Кава",
  "category": "Напої",
  "fact": "Кава — другий найпопулярніший напій у світі після води",
  "hint": "Ранковий напій",
  "aliases": "кофе"
}
```

---

## ✅ Тестування

### Запуск всіх тестів

```bash
mvn test
```

**Результат:**
```
Tests run: 51, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### Структура тестів

| Тест-клас | Кількість | Тип | Що тестує |
|-----------|-----------|-----|-----------|
| `MachineControllerTest` | 10 | Unit | Pour logic, achievements, validation |
| `AuthControllerTest` | 11 | Unit | Register, login, validation |
| `LiquidRepositoryTest` | 10 | Unit | JPQL queries, searchByAlias |
| `DataInitializerTest` | 9 | Unit | JSON parsing, admin creation |
| `IntegrationTests` | 11 | Integration | End-to-end flows |

### Запуск окремого тест-класу

```bash
mvn test -Dtest=MachineControllerTest
```

### Покриття коду

Для генерації звіту покриття (опціонально):
```bash
# Додати до pom.xml:
<plugin>
  <groupId>org.jacoco</groupId>
  <artifactId>jacoco-maven-plugin</artifactId>
  <version>0.8.11</version>
</plugin>

# Запустити:
mvn clean test jacoco:report

# Звіт: target/site/jacoco/index.html
```

---

## ⚙️ Конфігурація

### application.properties

```properties
# Server
server.port=8080

# Database (H2 file-based)
spring.datasource.url=jdbc:h2:file:./data/coffeedb
spring.datasource.username=sa
spring.datasource.password=
spring.datasource.driver-class-name=org.h2.Driver

# JPA/Hibernate
spring.jpa.hibernate.ddl-auto=update
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.show-sql=false

# Security
spring.security.user.name=admin
spring.security.user.password=admin123
```

### Профілі

- **default** — H2 file-based (production-like)
- **dev** — H2 in-memory (для тестів)

Активувати профіль:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Змінні середовища (опціонально)

```bash
export DB_URL=jdbc:postgresql://localhost:5432/coffeedb
export DB_USERNAME=coffee_admin
export DB_PASSWORD=coffee123

mvn spring-boot:run
```

---

## 🔧 Розробка

### Додавання нової речовини

1. Відкрити `src/main/resources/data/substances_db.json`
2. Додати новий об'єкт:
```json
{
  "code": 101,
  "name": "Нова Рідина",
  "category": "Напої",
  "fact": "Цікавий факт про рідину",
  "hint": "Підказка для гравця",
  "aliases": "синонім1|синонім2"
}
```
3. Видалити `data/coffeedb.mv.db`
4. Перезапустити додаток

### Додавання нового досягнення

1. Відкрити `MachineController.java`
2. Додати перевірку в `checkAchievements()`:
```java
if (total == 75) achievements.add("Нове Досягнення");
```
3. Оновити `UserController.java` → `getAchievements()`:
```java
achievements.add(Map.of(
    "name", "Нове Досягнення",
    "description", "Відкрити 75 речовин",
    "unlocked", totalDiscovered >= 75
));
```

### Додавання нового endpoint

1. Створити метод в контролері:
```java
@GetMapping("/api/example")
public ResponseEntity<?> example() {
    return ResponseEntity.ok(Map.of("message", "Hello"));
}
```
2. Оновити `SecurityConfig.java` якщо потрібен доступ без авторизації:
```java
.requestMatchers("/api/example").permitAll()
```
3. Додати тест в `IntegrationTests.java`:
```java
@Test
void exampleEndpoint() throws Exception {
    mockMvc.perform(get("/api/example"))
        .andExpect(status().isOk());
}
```

### Hot Reload (Spring Boot DevTools)

Додати до `pom.xml`:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <scope>runtime</scope>
    <optional>true</optional>
</dependency>
```

Зміни в коді автоматично перезавантажуються.

---

## 🐛 Troubleshooting

### Проблема: Port 8080 already in use

**Рішення:**
```bash
# Windows
netstat -ano | findstr :8080
taskkill /PID <PID> /F

# Linux/Mac
lsof -ti:8080 | xargs kill -9
```

Або змінити порт в `application.properties`:
```properties
server.port=8081
```

### Проблема: Tests fail with "UnnecessaryStubbingException"

**Причина:** Mockito strict stubbing mode.

**Рішення:** Використовувати `lenient()`:
```java
@BeforeEach
void setUp() {
    lenient().when(mock.method()).thenReturn(value);
}
```

### Проблема: Database locked

**Причина:** H2 файл відкритий іншим процесом.

**Рішення:**
```bash
# Зупинити всі Java процеси
pkill java

# Видалити lock файл
rm data/coffeedb.mv.db.lock

# Перезапустити
mvn spring-boot:run
```

### Проблема: 401 Unauthorized на всіх запитах

**Причина:** Сесія не створена або cookie не передається.

**Рішення:**
- Перевірити що `credentials: 'same-origin'` в `fetch()`
- Перевірити що `/api/auth/login` повертає `Set-Cookie`
- Очистити cookies браузера

### Проблема: Maven build fails

**Рішення:**
```bash
# Очистити кеш Maven
mvn clean

# Перезавантажити dependencies
mvn dependency:purge-local-repository

# Rebuild
mvn clean install
```

---

## 📚 Корисні ресурси

### Документація
- [Spring Boot Reference](https://docs.spring.io/spring-boot/docs/3.2.5/reference/html/)
- [Spring Security](https://docs.spring.io/spring-security/reference/)
- [Spring Data JPA](https://docs.spring.io/spring-data/jpa/docs/current/reference/html/)
- [Hibernate ORM](https://hibernate.org/orm/documentation/6.4/)
- [Springdoc OpenAPI](https://springdoc.org/)

### Інструменти
- [Postman](https://www.postman.com/) — тестування API
- [DBeaver](https://dbeaver.io/) — GUI для БД
- [IntelliJ IDEA](https://www.jetbrains.com/idea/) — IDE (рекомендовано)

### Навчання
- [Baeldung Spring Tutorials](https://www.baeldung.com/spring-tutorial)
- [Spring Guides](https://spring.io/guides)

---

## 📝 Ліцензія

MIT License - використовуй вільно для навчання та комерційних проєктів.

---

## 👨‍💻 Автор

Курсова робота з веб-технологій, 2026

**Контакти:**
- GitHub: [ваш профіль]
- Email: [ваш email]

---

## 🙏 Подяки

- SCP Foundation за натхнення
- Spring Team за чудовий фреймворк
- Всім тестерам та рев'юверам

---

**Приємної розробки! ☕**
