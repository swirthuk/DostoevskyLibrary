# Библиотека ВУЗа им. Ф. М. Достоевского

Десктопное приложение для автоматизации университетской библиотеки: электронный каталог,
учёт физических экземпляров, читатели, выдача и возврат книг, история операций,
две роли с разграничением прав.

**Стек:** Java 25, JavaFX 22.0.1 (FXML + CSS), MySQL, JDBC, BCrypt, Maven, JUnit 5.

---

## Скриншоты

| | |
|---|---|
| ![Вход](docs/screenshots/login.png) | ![Обзор фонда](docs/screenshots/librarian-overview.png) |
| Экран входа | Обзор фонда: показатели и последние операции |
| ![Каталог](docs/screenshots/librarian-catalog.png) | ![Выдача](docs/screenshots/librarian-issue.png) |
| Каталог библиотекаря | Выдача книги |
| ![Возврат](docs/screenshots/librarian-return.png) | ![История](docs/screenshots/librarian-history.png) |
| Возврат книги | История операций |
| ![Экземпляры](docs/screenshots/librarian-copies.png) | ![Читатели](docs/screenshots/librarian-readers.png) |
| Экземпляры фонда | Читатели и их выдачи |
| ![Карточки](docs/screenshots/reader-catalog-cards.png) | ![Карточка книги](docs/screenshots/book-card.png) |
| Каталог читателя: карточки | Карточка книги |

---

## Требования

| Компонент | Версия |
|---|---|
| JDK | 25 (`JAVA_HOME` должен указывать на него) |
| Maven | 3.9+ |
| MySQL Server | 5.5+ (проверено на 5.5.23) |
| Кодировка | `utf8mb4` — иначе кириллица сохраняется «кракозябрами» |

Maven не обязан быть в `PATH`: `mvnw.cmd` в корне проекта сам находит Maven
(`MAVEN_HOME` → `build\tools\apache-maven-3.9.9` → `PATH`). На этой машине
дистрибутив лежит в `build\tools\apache-maven-3.9.9` (каталог `build/` в Git не попадает).

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot'
$mvn = 'build\tools\apache-maven-3.9.9\bin\mvn.cmd'
```

---

## Быстрый старт

```powershell
# 1. База данных (скрипт пересоздаёт её целиком)
mysql -u root -p --default-character-set=utf8mb4 < database/schema.sql
mysql -u root -p --default-character-set=utf8mb4 < database/seed.sql

# 2. Настройка подключения
Copy-Item src\main\resources\application.properties.example src\main\resources\application.properties
notepad src\main\resources\application.properties

# 3. Сборка и тесты
.\mvnw.cmd clean test

# 4. Запуск
.\mvnw.cmd javafx:run      # или: .\run.cmd
```

Вход: `admin / admin123` (библиотекарь) или `ivanov / reader123` (читатель).

---

## База данных

Структура — §3 ТЗ, семь таблиц:

| Таблица | Ключ | Особенности |
|---|---|---|
| `authors` | `author_id` | ФИО, 1:M к книгам |
| `books` | **`isbn` CHAR(13)** | название, год издания, издательство, серия, язык, жанр, классификация, автор |
| `book_copies` | `copy_id` | ISBN, **уникальный инвентарный номер**, статус: Доступен / Выдан / Повреждён / Списан |
| `readers` | `reader_id` | категория (Студент / Преподаватель / Сотрудник ВУЗа), билет и форма обучения у студентов; логин и хеш — либо оба заполнены, либо оба NULL |
| `library_staff` | `staff_id` | ФИО, должность, уникальный логин, хеш пароля |
| `halls` | `hall_id` | название зала |
| `loans` | `loan_id` | читатель, экземпляр, сотрудник, даты выдачи/планового/фактического возврата, **зал выдачи и зал возврата** |

Статус выдачи отдельным полем не хранится: «активна» = `actual_return_date IS NULL`,
«просрочена» = активна и `planned_return_date < CURDATE()`.

Проверка кодировки после seed:

```sql
SELECT title, HEX(title) FROM dostoevsky_library.books WHERE isbn = '9785389012356';
-- «Идиот» должно дать D098D0B4D0B8D0BED182
```

---

## Конфигурация

Параметры подключения **не хранятся в исходном коде**. Приоритет:

1. параметры JVM: `-Ddb.url=... -Ddb.user=... -Ddb.password=...`
2. переменные окружения: `DB_URL`, `DB_USER`, `DB_PASSWORD`
3. файл `src/main/resources/application.properties` (в `.gitignore`)
4. значения по умолчанию: `localhost:3306/dostoevsky_library`, пользователь `root`, пустой пароль

---

## Сборка, тесты, запуск

```powershell
.\mvnw.cmd clean test      # компиляция + JUnit 5
.\mvnw.cmd -o clean test   # офлайн, если зависимости уже скачаны
.\mvnw.cmd javafx:run      # штатный запуск
.\run.cmd                  # запуск без Maven (сборка javac)
```

`mvn clean` не сработает, пока приложение запущено: оно держит `target/javafx-cache`.

Тесты: 41 — модульные (BCrypt, ISBN) и интеграционные против реальной MySQL
(`BookServiceIT`, `LoanServiceIT`, `ReaderServiceIT`, `AuthServiceIT`, `HallServiceIT`).
Временные записи удаляются в `@AfterEach`.

---

## Роли и доступ

| Роль | Разделы |
|---|---|
| **Библиотекарь** (`library_staff`) | Обзор, Каталог, Выдача, Возврат, История, Экземпляры, Читатели, Залы |
| **Читатель** (`readers`) | Главная (свои выдачи), Каталог с фильтрами и карточкой книги |

- Вход — одна форма на обе роли: сначала проверяется сотрудник, затем читатель.
- Регистрация — только читателя, с экрана входа или библиотекарем; библиотекарем
  зарегистрироваться нельзя.
- Права проверяются в Service Layer (`Session.requireLibrarian()`), а не только
  скрытием кнопок: изменение каталога и выдача без сессии библиотекаря отклоняются.
- Пароли хранятся только как BCrypt-хеши.

### Учётные записи из seed

| Логин | Пароль | Роль |
|---|---|---|
| `admin`, `smirnova` | `admin123` | библиотекари |
| `ivanov`, `petrova`, `sidorov` | `reader123` | читатели |

Новый хеш: `jshell --class-path "$env:USERPROFILE\.m2\repository\org\mindrot\jbcrypt\0.4\jbcrypt-0.4.jar"`
→ `BCrypt.hashpw("пароль", BCrypt.gensalt(12))`.

---

## Визуальная система

Скандинавский редакционный дизайн (ориентир — deichman.no): бумажный фон, сдержанная
палитра, крупная антиква в заголовках, волосяные линии вместо теней.

| Роль | Значение |
|---|---|
| Фон | `#FBFAF6`, панели `#FFFFFF`, боковая панель `#F5F2EB` |
| Текст | `#17150F`, вторичный `#6E6A60` |
| Линии | `#E3DFD5` |
| Акцент | `#1E4D3B`, мягкий `#E7EFE9`; внимание `#A6402F` |
| Шрифты | **IBM Plex Serif** (заголовки), **IBM Plex Sans** (интерфейс), локально, OFL |

Стили — [app.css](src/main/resources/css/app.css), шрифты — [fonts](src/main/resources/fonts),
загрузка — [Fonts.java](src/main/java/com/dostoevsky/library/util/Fonts.java).
Каркас: постоянная боковая навигация, рабочая область 1440×820 (сжимается до 1024×640).
Обложки книг — типографские заглушки с инициалами названия, без случайных изображений.

---

## Структура проекта

```
DostoevskyLibrary/
├── pom.xml
├── run.cmd
├── README.md
├── .gitignore
├── database/            schema.sql, seed.sql
├── docs/screenshots/    скриншоты для README
└── src/
    ├── main/
    │   ├── java/com/dostoevsky/library/
    │   │   ├── Main.java
    │   │   ├── config/      DatabaseConfig
    │   │   ├── model/       Book, BookCopy, Loan, Reader, LibraryStaff, Hall, Author,
    │   │   │                Role, AuthenticatedUser
    │   │   ├── dao/         JDBC-доступ (все запросы параметризованы)
    │   │   ├── service/     бизнес-логика, Session, LibraryException, транзакции
    │   │   ├── controller/  экраны JavaFX и Navigation
    │   │   └── util/        DBUtil, BCryptUtil, Fonts, Styles, EmptyStates
    │   └── resources/
    │       ├── fxml/        12 экранов и форм
    │       ├── css/app.css
    │       ├── fonts/       IBM Plex (TTF)
    │       └── application.properties.example
    └── test/java/           JUnit 5
```

---

## Отступления от ТЗ и противоречия в нём

1. **Тип `YEAR`.** MySQL принимает только 1901–2155, поэтому `books.year` хранит
   **год издания** (переиздания), а не год написания. «Идиот» 1868 года в `YEAR`
   не сохраняется. Если нужен исторический год — меняется один тип на `SMALLINT`.
2. **«Восемь таблиц».** В §3 перечислены семь таблиц; §3.8 описывает связи, а не таблицу.
   Создано семь — восьмую без согласования не добавлял.
3. **MySQL 8.** По согласованию используется установленный MySQL 5.5.23;
   `CHECK`-ограничения продублированы проверками в Service Layer.
4. **Промежуточная таблица авторства** не создавалась (запрещено §3.8).

---

## Известные ограничения

- Обложки — типографские заглушки: реальных изображений в проекте нет (ТЗ допускает
  аккуратные локальные заглушки).
- Читатель не оформляет выдачу сам — это делает библиотекарь (по §4.1 и §8.1 ТЗ).
- Удаление читателя с историей выдач не предусмотрено: история должна сохраняться.
- Самостоятельной регистрации библиотекарей нет — только через SQL/seed (§4.3 ТЗ).
- Работа рассчитана на локальную сеть/один компьютер; конкурентный доступ
  защищён блокировкой строки экземпляра в транзакции выдачи.

---

## Этапы

| Этап | Содержание | Статус |
|---|---|---|
| Э0 | Maven, JUnit 5, `.gitignore`, README, конфиг БД вне кода | готов |
| Э1 | Схема БД по ТЗ, seed, модели, DAO, сервисы, транзакции | готов |
| Э2 | Экран входа, роли, регистрация читателя, проверки прав | готов |
| Э3 | Визуальная система, каркас с боковой навигацией | готов |
| Э4 | Выдача, возврат, история операций | готов |
| Э5 | Экземпляры, читатели, залы | готов |
| Э6 | Каталог читателя: фильтры, карточки, карточка книги | готов |
| Э7 | Пустые состояния, последние операции, история экземпляра, документация | готов |
