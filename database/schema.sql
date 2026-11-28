-- ============================================================
-- Схема базы данных: Библиотека ВУЗа им. Ф. М. Достоевского
-- MySQL 5.5+ / 8.0+. Кодировка — utf8mb4.
--
-- ВНИМАНИЕ: скрипт пересоздаёт базу данных целиком.
-- Требования ТЗ: 8 таблиц, ISBN — первичный ключ книги,
-- инвентарный номер — уникальный идентификатор экземпляра,
-- выдача и возврат привязаны к залам.
-- ============================================================

-- Сервер MySQL 5.5 по умолчанию использует latin1; без этого
-- кириллица сохраняется как «кракозябры».
SET NAMES utf8mb4;

DROP DATABASE IF EXISTS dostoevsky_library;
CREATE DATABASE dostoevsky_library
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE dostoevsky_library;

-- ============================================================
-- 1. Авторы
-- ============================================================
CREATE TABLE authors (
    author_id   INT          NOT NULL AUTO_INCREMENT,
    full_name   VARCHAR(150) NOT NULL,
    PRIMARY KEY (author_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 2. Книги
--    ISBN — первичный ключ (CHAR(13), формат ISBN-13).
--    У одной книги ровно один автор (1:M).
-- ============================================================
CREATE TABLE books (
    isbn            CHAR(13)     NOT NULL,
    title           VARCHAR(255) NOT NULL,
    -- ТЗ требует тип YEAR. Диапазон YEAR в MySQL — 1901..2155, поэтому здесь
    -- хранится год ИЗДАНИЯ (переиздания), а не год написания произведения.
    `year`          YEAR         NULL,
    publisher       VARCHAR(100) NULL,
    series          VARCHAR(100) NULL,
    language        VARCHAR(30)  NULL,
    genre           VARCHAR(50)  NULL,
    classification  VARCHAR(30)  NULL,
    author_id       INT          NOT NULL,
    PRIMARY KEY (isbn),
    KEY idx_books_author (author_id),
    CONSTRAINT fk_books_author FOREIGN KEY (author_id)
        REFERENCES authors (author_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 3. Физические экземпляры
--    Инвентарный номер уникален. Статусы:
--    Доступен / Выдан / Повреждён / Списан.
-- ============================================================
CREATE TABLE book_copies (
    copy_id           INT         NOT NULL AUTO_INCREMENT,
    isbn              CHAR(13)    NOT NULL,
    inventory_number  VARCHAR(30) NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'Доступен',
    PRIMARY KEY (copy_id),
    UNIQUE KEY uq_copies_inventory (inventory_number),
    KEY idx_copies_isbn (isbn),
    CONSTRAINT fk_copies_book FOREIGN KEY (isbn)
        REFERENCES books (isbn)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    -- На MySQL 8.0.16+ ограничение действует, на 5.5 проверяется в Service Layer.
    CONSTRAINT chk_copies_status
        CHECK (status IN ('Доступен', 'Выдан', 'Повреждён', 'Списан'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 4. Читатели
--    Учётная запись необязательна: логин и хеш пароля либо оба
--    заполнены, либо оба NULL. Логин уникален.
--    Студенту нужны билет и форма обучения.
-- ============================================================
CREATE TABLE readers (
    reader_id      INT          NOT NULL AUTO_INCREMENT,
    full_name      VARCHAR(100) NOT NULL,
    phone          VARCHAR(25)  NULL,
    email          VARCHAR(100) NULL,
    reader_type    VARCHAR(30)  NOT NULL,
    student_ticket VARCHAR(30)  NULL,
    study_form     VARCHAR(30)  NULL,
    login          VARCHAR(45)  NULL,
    password_hash  VARCHAR(255) NULL,
    PRIMARY KEY (reader_id),
    UNIQUE KEY uq_readers_login (login),
    CONSTRAINT chk_readers_type
        CHECK (reader_type IN ('Студент', 'Преподаватель', 'Сотрудник ВУЗа')),
    CONSTRAINT chk_readers_account
        CHECK ((login IS NULL AND password_hash IS NULL)
            OR (login IS NOT NULL AND password_hash IS NOT NULL)),
    CONSTRAINT chk_readers_student
        CHECK (reader_type <> 'Студент'
            OR (student_ticket IS NOT NULL AND study_form IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 5. Сотрудники библиотеки
--    У каждого обязательна учётная запись; логин уникален.
-- ============================================================
CREATE TABLE library_staff (
    staff_id       INT          NOT NULL AUTO_INCREMENT,
    full_name      VARCHAR(100) NOT NULL,
    position       VARCHAR(45)  NOT NULL,
    login          VARCHAR(45)  NOT NULL,
    password_hash  VARCHAR(255) NOT NULL,
    PRIMARY KEY (staff_id),
    UNIQUE KEY uq_staff_login (login)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 6. Залы
-- ============================================================
CREATE TABLE halls (
    hall_id  INT         NOT NULL AUTO_INCREMENT,
    name     VARCHAR(45) NOT NULL,
    PRIMARY KEY (hall_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 7. Выдачи
--    Пока книга не возвращена: actual_return_date и return_hall_id = NULL.
--    Возврат заполняет дату и зал возврата. История не удаляется.
-- ============================================================
CREATE TABLE loans (
    loan_id             INT  NOT NULL AUTO_INCREMENT,
    reader_id           INT  NOT NULL,
    copy_id             INT  NOT NULL,
    staff_id            INT  NOT NULL,
    issue_date          DATE NOT NULL,
    planned_return_date DATE NOT NULL,
    actual_return_date  DATE NULL,
    issue_hall_id       INT  NOT NULL,
    return_hall_id      INT  NULL,
    PRIMARY KEY (loan_id),
    KEY idx_loans_reader (reader_id),
    KEY idx_loans_copy (copy_id),
    KEY idx_loans_staff (staff_id),
    KEY idx_loans_issue_hall (issue_hall_id),
    KEY idx_loans_return_hall (return_hall_id),
    CONSTRAINT fk_loans_reader FOREIGN KEY (reader_id)
        REFERENCES readers (reader_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_loans_copy FOREIGN KEY (copy_id)
        REFERENCES book_copies (copy_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_loans_staff FOREIGN KEY (staff_id)
        REFERENCES library_staff (staff_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_loans_issue_hall FOREIGN KEY (issue_hall_id)
        REFERENCES halls (hall_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_loans_return_hall FOREIGN KEY (return_hall_id)
        REFERENCES halls (hall_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_loans_dates
        CHECK (planned_return_date >= issue_date),
    CONSTRAINT chk_loans_return
        CHECK ((actual_return_date IS NULL AND return_hall_id IS NULL)
            OR (actual_return_date IS NOT NULL AND return_hall_id IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
