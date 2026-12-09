/** Раздел «Обзор фонда»: показатели, последние операции, популярные книги. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { openBookCard, coverBlock, table } from './common.js';

export default {
    key: 'overview',
    icon: 'home',
    navTitle: 'Обзор',
    title: 'Обзор фонда',
    subtitle: 'Сводные показатели библиотеки',
    roles: ['LIBRARIAN'],

    async render(host) {
        const [stats, recent, books] = await Promise.all([
            api.get('/stats'),
            api.get('/loans?scope=recent&limit=6'),
            api.get('/books')
        ]);

        const cards = [
            ['Книг в каталоге', stats.totalBooks, 'book', ''],
            ['Всего экземпляров', stats.totalCopies, 'copies', ''],
            ['Доступно экземпляров', stats.availableCopies, 'check', ''],
            ['Выдано экземпляров', stats.issuedCopies, 'issue', ''],
            ['Активных выдач', stats.activeLoans, 'history', ''],
            ['Просроченных выдач', stats.overdueLoans, 'alert', stats.overdueLoans ? 'alert' : ''],
            ['Читателей', stats.totalReaders, 'readers', ''],
            ['Залов', stats.totalHalls, 'halls', '']
        ].map(([label, value, iconName, tone]) => `
            <div class="stat ${tone}">
                <div class="stat-icon">${ui.icon(iconName, 17)}</div>
                <div class="stat-value">${value}</div>
                <div class="stat-label">${label}</div>
            </div>`).join('');

        const recentRows = recent.map((loan) => `
            <tr>
                <td>${ui.escapeHtml(loan.bookTitle || '—')}</td>
                <td>${ui.escapeHtml(loan.readerName || '—')}</td>
                <td>${ui.fmtDate(loan.issueDate)}</td>
                <td>${ui.fmtDate(loan.plannedReturnDate)}</td>
                <td>${ui.loanStatusChip(loan)}</td>
            </tr>`);

        const popular = books.filter((book) => book.availableCopies > 0).slice(0, 5);
        const popularCards = popular.map((book) => `
            <article class="book-card" data-isbn="${ui.escapeHtml(book.isbn)}">
                ${coverBlock(book)}
                <div class="book-card-body">
                    <div class="book-card-title">${ui.escapeHtml(book.title)}</div>
                    <div class="book-card-author">${ui.escapeHtml(book.authorName || '—')}</div>
                    <div class="book-card-foot">
                        <span class="chip chip-ok">Доступно: ${book.availableCopies}</span>
                    </div>
                </div>
            </article>`).join('');

        host.innerHTML = `
            <div class="cards-grid">${cards}</div>

            <section class="panel">
                <div class="panel-head">
                    <h3>Последние операции</h3>
                    <button class="btn btn-sm" id="allHistory">Вся история ${ui.icon('chevron', 14)}</button>
                </div>
                ${recent.length
                    ? table(['Книга', 'Читатель', 'Выдана', 'Срок', 'Статус'], recentRows)
                    : ui.empty('Операций пока нет')}
            </section>

            <section class="panel">
                <div class="panel-head">
                    <h3>Популярные книги</h3>
                    <button class="btn btn-sm" id="allBooks">Все книги ${ui.icon('chevron', 14)}</button>
                </div>
                <div class="panel-body">
                    ${popular.length
                        ? `<div class="books-grid">${popularCards}</div>`
                        : ui.empty('Нет доступных книг')}
                </div>
            </section>`;

        host.querySelector('#allHistory').addEventListener('click', () => {
            location.hash = '#/history';
        });
        host.querySelector('#allBooks').addEventListener('click', () => {
            location.hash = '#/catalog';
        });
        host.querySelectorAll('.book-card').forEach((card) => {
            card.addEventListener('click', async () => {
                const book = books.find((item) => item.isbn === card.dataset.isbn);
                if (book) {
                    await openBookCard(book, { editable: true });
                }
            });
        });
        ui.bindCovers(host);
    }
};
