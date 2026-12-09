/**
 * Общее для разделов: обложки, карточка книги, вспомогательные функции.
 */

import { api } from '../api.js';
import * as ui from '../ui.js';

/** Внутренности «обложки»: картинка + запасные инициалы. */
export function coverInner(book) {
    return `<img class="cover-img" src="${ui.coverUrl(book.isbn)}"
                 alt="Обложка «${ui.escapeHtml(book.title)}»" loading="lazy">
            <span class="cover-fallback hidden">${ui.escapeHtml(ui.initials(book.title))}</span>`;
}

export function coverBlock(book, className = 'cover') {
    return `<div class="${className}">${coverInner(book)}</div>`;
}

/** Заполняет <select> вариантами. */
export function fillSelect(select, items, { value, label, placeholder = null }) {
    const options = items.map((item) =>
        `<option value="${ui.escapeHtml(value(item))}">${ui.escapeHtml(label(item))}</option>`);
    if (placeholder) {
        options.unshift(`<option value="">${ui.escapeHtml(placeholder)}</option>`);
    }
    select.innerHTML = options.join('');
    return select;
}

export function readerLabel(reader) {
    return reader.readerType ? `${reader.fullName} · ${reader.readerType}` : reader.fullName;
}

export function copyLabel(copy) {
    return `${copy.inventoryNumber} — ${copy.bookTitle || copy.isbn}`;
}

/** Простая таблица из массива строк. */
export function table(columns, rows, emptyText = 'Пока пусто') {
    if (!rows.length) {
        return ui.empty(emptyText);
    }
    const head = columns.map((column) => `<th>${ui.escapeHtml(column)}</th>`).join('');
    return `<div class="table-wrap"><table class="table">
        <thead><tr>${head}</tr></thead>
        <tbody>${rows.join('')}</tbody></table></div>`;
}

export const LOAN_SCOPE = {
    all: '/loans?scope=all',
    active: '/loans?scope=active',
    overdue: '/loans?scope=overdue'
};

/**
 * Карточка книги в модальном окне: библиография, обложка, экземпляры.
 * Для библиотекаря доступны загрузка и удаление обложки.
 */
export async function openBookCard(book, { editable = false } = {}) {
    const facts = [
        ['Автор', book.authorName || '—'],
        ['Год издания', book.year || '—'],
        ['Издательство', book.publisher || '—'],
        ['Серия', book.series || '—'],
        ['Язык', book.language || '—'],
        ['Жанр', book.genre || '—'],
        ['Классификация', book.classification || '—'],
        ['Доступно', `${book.availableCopies} экземпляр(ов)`]
    ].map(([key, value]) => `<dt>${key}</dt><dd>${ui.escapeHtml(value)}</dd>`).join('');

    const coverActions = editable
        ? `<div class="row" style="margin-top:16px">
               <button class="btn btn-sm" id="uploadCoverBtn">${ui.icon('plus', 15)} Загрузить обложку</button>
               <button class="btn btn-sm btn-danger" id="removeCoverBtn">Удалить обложку</button>
               <input type="file" id="coverFileInput" accept="image/png,image/jpeg,image/webp" hidden>
           </div>`
        : '';

    const body = `
        <div class="row" style="align-items:flex-start;gap:22px;flex-wrap:nowrap">
            <div style="flex:none">
                <div class="cover card-cover" id="bookCardCover">${coverInner(book)}</div>
            </div>
            <div style="flex:1;min-width:0">
                <p class="muted small" style="margin:0 0 8px">ISBN ${ui.escapeHtml(book.isbn)}</p>
                <dl class="kv">${facts}</dl>
                ${coverActions}
            </div>
        </div>
        <div class="divider"></div>
        <div class="section-head" style="margin-bottom:10px">
            <h2 style="font-size:18px">Экземпляры</h2>
        </div>
        <div id="bookCopies">${ui.loader('Загружаем экземпляры…')}</div>`;

    const modal = ui.openModal({ title: book.title, body, wide: true });
    const coverBox = modal.body.querySelector('#bookCardCover');
    ui.bindCovers(modal.body);

    try {
        const copies = await api.get('/copies?isbn=' + encodeURIComponent(book.isbn));
        const target = modal.body.querySelector('#bookCopies');
        target.innerHTML = copies.length
            ? table(['Инвентарный номер', 'Статус'], copies.map((copy) => `
                <tr>
                    <td>${ui.escapeHtml(copy.inventoryNumber)}</td>
                    <td>${ui.copyStatusChip(copy.status)}</td>
                </tr>`), 'Экземпляров пока нет')
            : ui.empty('Экземпляров пока нет');
    } catch (error) {
        modal.body.querySelector('#bookCopies').innerHTML =
            `<div class="form-error">${ui.escapeHtml(error.message)}</div>`;
    }

    if (!editable) {
        return;
    }

    const fileInput = modal.body.querySelector('#coverFileInput');
    const uploadBtn = modal.body.querySelector('#uploadCoverBtn');
    const removeBtn = modal.body.querySelector('#removeCoverBtn');

    uploadBtn.addEventListener('click', () => fileInput.click());

    fileInput.addEventListener('change', async () => {
        const file = fileInput.files[0];
        if (!file) {
            return;
        }
        uploadBtn.disabled = true;
        try {
            await api.uploadCover(book.isbn, file);
            ui.bumpCover(book.isbn);
            coverBox.innerHTML = coverInner(book);
            ui.bindCovers(coverBox);
            ui.toast('Обложка обновлена', 'ok', 'Книга');
            ui.notify('ok', 'Обложка', `«${book.title}» — новая обложка`);
        } catch (error) {
            ui.toast(error.message, 'error', 'Не удалось загрузить обложку');
        } finally {
            uploadBtn.disabled = false;
            fileInput.value = '';
        }
    });

    removeBtn.addEventListener('click', async () => {
        if (!await ui.confirmDialog('Удалить обложку этой книги?')) {
            return;
        }
        try {
            await api.del('/covers/' + encodeURIComponent(book.isbn));
            ui.bumpCover(book.isbn);
            coverBox.innerHTML = coverInner(book);
            ui.bindCovers(coverBox);
            ui.toast('Обложка удалена', 'ok', 'Книга');
            ui.notify('warn', 'Обложка', `«${book.title}» — обложка удалена`);
        } catch (error) {
            ui.toast(error.message, 'error', 'Не удалось удалить обложку');
        }
    });
}
