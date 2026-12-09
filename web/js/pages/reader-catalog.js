/** Каталог для читателя: фильтры, карточки и таблица. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { coverBlock, openBookCard, table } from './common.js';

export default {
    key: 'reader-catalog',
    icon: 'catalog',
    navTitle: 'Каталог',
    title: 'Каталог книг',
    subtitle: 'Что есть в фонде библиотеки',
    roles: ['READER'],

    async render(host, ctx) {
        const books = await api.get('/books');
        const genres = [...new Set(books.map((book) => book.genre).filter(Boolean))].sort();
        const languages = [...new Set(books.map((book) => book.language).filter(Boolean))].sort();

        let query = ctx.params.get('q') || '';
        let genre = '';
        let language = '';
        let onlyAvailable = false;
        let view = 'cards';

        host.innerHTML = `
            <div class="toolbar">
                <input class="input grow" id="search" type="search"
                       placeholder="Название, автор или ISBN" value="${ui.escapeHtml(query)}">
                <select class="select" id="genre" style="width:180px">
                    <option value="">Все жанры</option>
                    ${genres.map((item) => `<option>${ui.escapeHtml(item)}</option>`).join('')}
                </select>
                <select class="select" id="language" style="width:170px">
                    <option value="">Все языки</option>
                    ${languages.map((item) => `<option>${ui.escapeHtml(item)}</option>`).join('')}
                </select>
                <label class="check"><input type="checkbox" id="available"><span>Только доступные</span></label>
                <div class="row" style="gap:6px">
                    <button class="btn btn-sm" id="viewCards" type="button">Карточки</button>
                    <button class="btn btn-sm" id="viewTable" type="button">Таблица</button>
                </div>
            </div>
            <div class="muted small" id="counter" style="margin-bottom:12px"></div>
            <div id="list"></div>`;

        const list = host.querySelector('#list');
        const counter = host.querySelector('#counter');

        const filtered = () => {
            const value = query.trim().toLowerCase();
            return books.filter((book) => {
                const matchesText = !value
                    || [book.title, book.authorName, book.isbn]
                        .filter(Boolean)
                        .some((field) => String(field).toLowerCase().includes(value));
                const matchesGenre = !genre || book.genre === genre;
                const matchesLanguage = !language || book.language === language;
                const matchesAvailable = !onlyAvailable || book.availableCopies > 0;
                return matchesText && matchesGenre && matchesLanguage && matchesAvailable;
            });
        };

        const draw = () => {
            const items = filtered();
            counter.textContent = `Найдено книг: ${items.length}`;

            if (!items.length) {
                list.innerHTML = ui.empty('Ничего не найдено — измените фильтры');
                return;
            }

            if (view === 'cards') {
                list.innerHTML = `<div class="books-grid">${items.map((book) => `
                    <article class="book-card" data-isbn="${ui.escapeHtml(book.isbn)}">
                        ${coverBlock(book)}
                        <div class="book-card-body">
                            <div class="book-card-title">${ui.escapeHtml(book.title)}</div>
                            <div class="book-card-author">${ui.escapeHtml(book.authorName || '—')}</div>
                            <div class="book-card-foot">
                                ${book.availableCopies > 0
                                    ? `<span class="chip chip-ok">Доступно: ${book.availableCopies}</span>`
                                    : '<span class="chip chip-returned">Нет в наличии</span>'}
                                ${book.year ? `<span class="small muted">${book.year}</span>` : ''}
                            </div>
                        </div>
                    </article>`).join('')}</div>`;
                ui.bindCovers(list);
                list.querySelectorAll('.book-card').forEach((card) => {
                    card.addEventListener('click', () => {
                        const book = books.find((item) => item.isbn === card.dataset.isbn);
                        if (book) {
                            openBookCard(book);
                        }
                    });
                });
            } else {
                const rows = items.map((book) => `
                    <tr>
                        <td>
                            <button class="title-link" data-isbn="${ui.escapeHtml(book.isbn)}">
                                ${ui.escapeHtml(book.title)}
                            </button>
                        </td>
                        <td>${ui.escapeHtml(book.authorName || '—')}</td>
                        <td>${book.year || '—'}</td>
                        <td>${ui.escapeHtml(book.genre || '—')}</td>
                        <td class="num">${book.availableCopies > 0
                            ? `<span class="chip chip-ok">${book.availableCopies}</span>`
                            : '<span class="chip chip-returned">0</span>'}</td>
                    </tr>`);
                list.innerHTML = `<section class="panel">${table(
                    ['Название', 'Автор', 'Год', 'Жанр', 'Доступно'], rows)}</section>`;
                list.querySelectorAll('[data-isbn]').forEach((button) => {
                    button.addEventListener('click', () => {
                        const book = books.find((item) => item.isbn === button.dataset.isbn);
                        if (book) {
                            openBookCard(book);
                        }
                    });
                });
            }
        };

        host.querySelector('#search').addEventListener('input', (event) => {
            query = event.target.value;
            draw();
        });
        host.querySelector('#genre').addEventListener('change', (event) => {
            genre = event.target.value;
            draw();
        });
        host.querySelector('#language').addEventListener('change', (event) => {
            language = event.target.value;
            draw();
        });
        host.querySelector('#available').addEventListener('change', (event) => {
            onlyAvailable = event.target.checked;
            draw();
        });
        host.querySelector('#viewCards').addEventListener('click', () => {
            view = 'cards';
            draw();
        });
        host.querySelector('#viewTable').addEventListener('click', () => {
            view = 'table';
            draw();
        });

        draw();
    }
};
