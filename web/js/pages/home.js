/** Личный кабинет читателя: текущие выдачи и сроки. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { table } from './common.js';

export default {
    key: 'home',
    icon: 'home',
    navTitle: 'Главная',
    title: 'Личный кабинет',
    subtitle: (user) => `Здравствуйте, ${user.displayName || user.login}!`,
    roles: ['READER'],

    async render(host) {
        const loans = await api.get('/loans/my');
        const active = loans.filter((loan) => !loan.actualReturnDate);
        const overdue = active.filter((loan) => loan.plannedReturnDate < ui.today());
        const returned = loans.length - active.length;

        const cards = `
            <div class="cards-grid">
                <div class="stat">
                    <div class="stat-icon">${ui.icon('book', 17)}</div>
                    <div class="stat-value">${active.length}</div>
                    <div class="stat-label">Книг на руках</div>
                </div>
                <div class="stat ${overdue.length ? 'alert' : ''}">
                    <div class="stat-icon">${ui.icon('alert', 17)}</div>
                    <div class="stat-value">${overdue.length}</div>
                    <div class="stat-label">Просрочено</div>
                </div>
                <div class="stat">
                    <div class="stat-icon">${ui.icon('history', 17)}</div>
                    <div class="stat-value">${returned}</div>
                    <div class="stat-label">Возвращено книг</div>
                </div>
            </div>`;

        const rows = active.map((loan) => `
            <tr>
                <td>${ui.escapeHtml(loan.bookTitle || '—')}</td>
                <td class="muted">${ui.escapeHtml(loan.inventoryNumber || '—')}</td>
                <td>${ui.fmtDate(loan.issueDate)}</td>
                <td>${ui.fmtDate(loan.plannedReturnDate)}</td>
                <td>${ui.loanStatusChip(loan)}</td>
            </tr>`);

        host.innerHTML = `
            ${cards}
            <section class="panel">
                <div class="panel-head"><h3>Мои текущие выдачи</h3></div>
                ${active.length
                    ? table(['Книга', 'Инв. номер', 'Выдана', 'Вернуть до', 'Статус'], rows)
                    : ui.empty('У вас нет активных выдач')}
            </section>
            <p class="muted small">
                Продлить или вернуть книгу можно у библиотекаря в зале выдачи.
            </p>`;
    }
};
