/** Раздел «Каталог книг» — для библиотекаря: поиск, добавление, правка, удаление. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { openBookCard, table } from './common.js';

export default {
    key: 'catalog',
    icon: 'catalog',
    navTitle: 'Каталог',
    title: 'Каталог книг',
    subtitle: 'Поиск, добавление и редактирование',
    roles: ['LIBRARIAN'],

    async render(host, ctx) {
        let books = await api.get('/books');
        let query = ctx.params.get('q') || '';

        host.innerHTML = `
            <div class="toolbar">
                <input class="input grow" id="search" type="search"
                       placeholder="Поиск по названию, автору, ISBN или жанру"
                       value="${ui.escapeHtml(query)}">
                <button class="btn" id="reset" type="button">Сбросить</button>
                <button class="btn btn-primary" id="add" type="button">
                    ${ui.icon('plus', 16)} Добавить книгу
                </button>
            </div>
            <div class="muted small" id="counter" style="margin-bottom:10px"></div>
            <section class="panel"><div id="tableWrap"></div></section>`;

        const wrap = host.querySelector('#tableWrap');
        const counter = host.querySelector('#counter');
        const search = host.querySelector('#search');

        const draw = () => {
            const value = query.trim().toLowerCase();
            const list = !value ? books : books.filter((book) =>
                [book.title, book.authorName, book.isbn, book.genre]
                    .filter(Boolean)
                    .some((field) => String(field).toLowerCase().includes(value)));

            counter.textContent = `${list.length} из ${books.length} книг в каталоге`;

            const rows = list.map((book) => `
                <tr>
                    <td>
                        <button class="title-link" data-card="${ui.escapeHtml(book.isbn)}">
                            ${ui.escapeHtml(book.title)}
                        </button>
                        <div class="small muted">ISBN ${ui.escapeHtml(book.isbn)}</div>
                    </td>
                    <td>${ui.escapeHtml(book.authorName || '—')}</td>
                    <td>${book.year || '—'}</td>
                    <td>${ui.escapeHtml(book.genre || '—')}</td>
                    <td class="num">${book.availableCopies}</td>
                    <td>
                        <div class="actions">
                            <button class="btn btn-sm" data-edit="${ui.escapeHtml(book.isbn)}">Изменить</button>
                            <button class="btn btn-sm btn-danger" data-del="${ui.escapeHtml(book.isbn)}">Удалить</button>
                        </div>
                    </td>
                </tr>`);

            wrap.innerHTML = table(
                ['Название', 'Автор', 'Год', 'Жанр', 'Доступно', 'Действия'],
                rows,
                value ? 'Ничего не найдено' : 'Каталог пуст');

            wrap.querySelectorAll('[data-card]').forEach((button) => {
                button.addEventListener('click', async () => {
                    const book = books.find((item) => item.isbn === button.dataset.card);
                    if (book) {
                        await openBookCard(book, { editable: true });
                        books = await api.get('/books');
                        draw();
                    }
                });
            });

            wrap.querySelectorAll('[data-edit]').forEach((button) => {
                button.addEventListener('click', () => {
                    const book = books.find((item) => item.isbn === button.dataset.edit);
                    if (book) {
                        openForm(book);
                    }
                });
            });

            wrap.querySelectorAll('[data-del]').forEach((button) => {
                button.addEventListener('click', async () => {
                    const book = books.find((item) => item.isbn === button.dataset.del);
                    if (!book) {
                        return;
                    }
                    if (!await ui.confirmDialog(`Удалить книгу «${book.title}» из каталога?`)) {
                        return;
                    }
                    try {
                        await api.del('/books/' + encodeURIComponent(book.isbn));
                        ui.toast('Книга удалена', 'ok', 'Каталог');
                        ui.notify('warn', 'Каталог', `Удалена книга «${book.title}»`);
                        books = await api.get('/books');
                        draw();
                    } catch (error) {
                        ui.toast(error.message, 'error', 'Не удалось удалить книгу');
                    }
                });
            });
        };

        search.addEventListener('input', () => {
            query = search.value;
            draw();
        });
        host.querySelector('#reset').addEventListener('click', () => {
            query = '';
            search.value = '';
            draw();
        });
        host.querySelector('#add').addEventListener('click', () => openForm(null));

        async function openForm(book) {
            const authors = await api.get('/authors');
            const options = authors.map((author) => `
                <option value="${author.authorId}" ${book && book.authorId === author.authorId ? 'selected' : ''}>
                    ${ui.escapeHtml(author.fullName)}
                </option>`).join('');

            const value = (field) => ui.escapeHtml(book?.[field] ?? '');

            const body = `
                <form id="bookForm">
                    <div class="row" style="gap:12px;flex-wrap:nowrap">
                        <label class="field" style="flex:1">
                            <span>ISBN (13 цифр)</span>
                            <input class="input" name="isbn" value="${value('isbn')}" ${book ? 'disabled' : ''} required>
                        </label>
                        <label class="field" style="width:130px">
                            <span>Год издания</span>
                            <input class="input" name="year" inputmode="numeric" value="${book?.year || ''}">
                        </label>
                    </div>
                    <label class="field">
                        <span>Название</span>
                        <input class="input" name="title" value="${value('title')}" required>
                    </label>
                    <label class="field">
                        <span>Автор</span>
                        <select class="select" name="authorId">${options}</select>
                    </label>
                    <div class="row" style="gap:12px">
                        <label class="field" style="flex:1">
                            <span>Издательство</span>
                            <input class="input" name="publisher" value="${value('publisher')}">
                        </label>
                        <label class="field" style="flex:1">
                            <span>Серия</span>
                            <input class="input" name="series" value="${value('series')}">
                        </label>
                    </div>
                    <div class="row" style="gap:12px">
                        <label class="field" style="flex:1">
                            <span>Язык</span>
                            <input class="input" name="language" value="${value('language')}">
                        </label>
                        <label class="field" style="flex:1">
                            <span>Жанр</span>
                            <input class="input" name="genre" value="${value('genre')}">
                        </label>
                        <label class="field" style="flex:1">
                            <span>Классификация</span>
                            <input class="input" name="classification" value="${value('classification')}">
                        </label>
                    </div>
                    <p class="form-error" id="formError" hidden></p>
                </form>`;

            const modal = ui.openModal({
                title: book ? 'Изменить книгу' : 'Новая книга',
                body,
                footer: `<button class="btn" data-cancel>Отмена</button>
                         <button class="btn btn-primary" data-save>Сохранить</button>`
            });

            const form = modal.body.querySelector('#bookForm');
            const errorBox = modal.body.querySelector('#formError');
            const field = (name) => form.querySelector(`[name="${name}"]`).value.trim();

            modal.footer.querySelector('[data-cancel]').addEventListener('click', modal.close);
            modal.footer.querySelector('[data-save]').addEventListener('click', async () => {
                errorBox.hidden = true;

                const payload = {
                    isbn: book ? book.isbn : field('isbn').replace(/[\s-]/g, ''),
                    title: field('title'),
                    authorId: Number(field('authorId')),
                    year: Number(field('year') || 0),
                    publisher: field('publisher') || null,
                    series: field('series') || null,
                    language: field('language') || null,
                    genre: field('genre') || null,
                    classification: field('classification') || null
                };

                try {
                    if (book) {
                        await api.put('/books/' + encodeURIComponent(book.isbn), payload);
                        ui.notify('ok', 'Каталог', `Изменена книга «${payload.title}»`);
                    } else {
                        await api.post('/books', payload);
                        ui.notify('ok', 'Каталог', `Добавлена книга «${payload.title}»`);
                    }
                    ui.toast('Сохранено', 'ok', 'Каталог');
                    modal.close();
                    books = await api.get('/books');
                    draw();
                } catch (error) {
                    errorBox.textContent = error.message;
                    errorBox.hidden = false;
                }
            });
        }

        draw();
        search.focus();
    }
};
