# ER-диаграмма

![ER-диаграмма](er-diagram.png)

Готовая картинка: `docs/er-diagram.png` (2230×1150). Её можно вставить в отчёт
или презентацию. Схема полностью совпадает с `database/schema.sql`.

## Как получить модель в MySQL Workbench (.mwb)

Файл `.mwb` — внутренний формат Workbench с привязкой к версии, поэтому он
не готовится вручную: Workbench строит модель сам из SQL за четыре шага.
Скрипт для этого уже подготовлен — [database/erd.sql](../database/erd.sql)
(это тот же `schema.sql`, но без `DROP DATABASE` / `CREATE DATABASE` / `USE`).

1. Открыть MySQL Workbench → **File → Import → Reverse Engineer SQL Script…**
2. **Select SQL script file** → указать `D:\DostoevskyLibrary\database\erd.sql` → **Next**.
3. **Select objects to reverse engineer** → раскрыть схему и таблицы
   (по умолчанию выбраны все) → **Execute** / **Next** до конца мастера.
4. На вкладке **EER Diagram** появится модель со связями.
   Сохранить: **File → Save Model As…** → `dostoevsky_library.mwb`.
   Картинка: **File → Export → Export as PNG…**

Если при импорте попросит соединение с сервером — оно не нужно на шаге 2:
мастер работает с файлом, а не с базой. Соединение понадобится только если
выбрать «Reverse Engineer from Database».

## Связи

| Дочерняя таблица | Поле | Родительская таблица | Кардинальность |
|---|---|---|---|
| `books` | `author_id` | `authors` | много книг у одного автора |
| `book_copies` | `isbn` | `books` | много экземпляров у одной книги |
| `loans` | `reader_id` | `readers` | много выдач у одного читателя |
| `loans` | `copy_id` | `book_copies` | много выдач у одного экземпляра (по времени) |
| `loans` | `staff_id` | `library_staff` | много выдач оформил один сотрудник |
| `loans` | `issue_hall_id` | `halls` | зал выдачи |
| `loans` | `return_hall_id` | `halls` | зал возврата (NULL, пока не возвращена) |

Все внешние ключи — `ON UPDATE CASCADE ON DELETE RESTRICT`: переименование
ключа подтягивается, а удаление связанной записи запрещено, чтобы не потерять
историю.

## Та же модель в Mermaid

Рендерится на GitHub и в большинстве редакторов Markdown:

```mermaid
erDiagram
    AUTHORS ||--o{ BOOKS : "author_id"
    BOOKS ||--o{ BOOK_COPIES : "isbn"
    READERS ||--o{ LOANS : "reader_id"
    BOOK_COPIES ||--o{ LOANS : "copy_id"
    LIBRARY_STAFF ||--o{ LOANS : "staff_id"
    HALLS ||--o{ LOANS : "issue_hall_id"
    HALLS ||--o{ LOANS : "return_hall_id"

    AUTHORS {
        int author_id PK
        varchar full_name
    }
    BOOKS {
        char isbn PK
        varchar title
        year year
        int author_id FK
    }
    BOOK_COPIES {
        int copy_id PK
        char isbn FK
        varchar inventory_number UK
        varchar status
    }
    READERS {
        int reader_id PK
        varchar full_name
        varchar reader_type
        varchar login UK
        varchar password_hash
    }
    LIBRARY_STAFF {
        int staff_id PK
        varchar full_name
        varchar position
        varchar login UK
    }
    HALLS {
        int hall_id PK
        varchar name
    }
    LOANS {
        int loan_id PK
        int reader_id FK
        int copy_id FK
        int staff_id FK
        date issue_date
        date planned_return_date
        date actual_return_date
        int issue_hall_id FK
        int return_hall_id FK
    }
```

## Перерисовать картинку

Скрипт рисования — [tools/erd.py](../tools/erd.py) (Python + Pillow):

```cmd
python tools\erd.py docs\er-diagram.png
```

Правки схемы вносятся в `schema.sql`, затем в `erd.sql` и в список таблиц
внутри `erd.py`.
