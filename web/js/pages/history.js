/** Раздел «История»: все выдачи с фильтрами. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { table } from './common.js';

export default {
    key: 'history',
    icon: 'history',
    navTitle: 'История',
    title: 'История операций',
    subtitle: 'Все выдачи и возвраты',
    roles: ['LIBRARIAN'],

    async render(host) {
        let loans = await api.get('/loans?scope=all');
        let query = '';
        let onlyOverdue = false;

        host.innerHTML = `
            <div class="toolbar">
                <input class="input grow" id="search" type="search"
                       placeholder="Поиск по книге, читателю или инвентарному номеру">
                <label class="check">
                    <input type="checkbox" id="overdue">
                    <span>Только просроченные</span>
                </label>
                <button class="btn" id="refresh" type="button">${ui.icon('refresh', 16)} Обновить</button>
            </div>
            <div class="muted small" id="counter" style="margin-bottom:10px"></div>
            <section class="panel"><div id="tableWrap"></div></section>`;

        const wrap = host.querySelector('#tableWrap');
        const counter = host.querySelector('#counter');

        const draw = () => {
            const value = query.trim().toLowerCase();
            const today = ui.today();
            const list = loans.filter((loan) => {
                const matchesText = !value
                    || String(loan.bookTitle || '').toLowerCase().includes(value)
                    || String(loan.readerName || '').toLowerCase().includes(value)
                    || String(loan.inventoryNumber || '').toLowerCase().includes(value);
                const overdue = !loan.actualReturnDate && loan.plannedReturnDate < today;
                const matchesOverdue = !onlyOverdue || overdue;
                return matchesText && matchesOverdue;
            });

            counter.textContent = `Показано ${list.length} из ${loans.length} записей`;

            const rows = list.map((loan) => `
                <tr>
                    <td>${ui.escapeHtml(loan.bookTitle || '—')}</td>
                    <td class="muted">${ui.escapeHtml(loan.inventoryNumber || '—')}</td>
                    <td>${ui.escapeHtml(loan.readerName || '—')}</td>
                    <td>${ui.fmtDate(loan.issueDate)}</td>
                    <td>${ui.fmtDate(loan.plannedReturnDate)}</td>
                    <td>${ui.fmtDate(loan.actualReturnDate)}</td>
                    <td>${ui.loanStatusChip(loan)}</td>
                </tr>`);

            wrap.innerHTML = table(
                ['Книга', 'Инв. номер', 'Читатель', 'Выдана', 'Срок', 'Возвращена', 'Статус'],
                rows,
                'Записей нет');
        };

        host.querySelector('#search').addEventListener('input', (event) => {
            query = event.target.value;
            draw();
        });
        host.querySelector('#overdue').addEventListener('change', (event) => {
            onlyOverdue = event.target.checked;
            draw();
        });
        host.querySelector('#refresh').addEventListener('click', async () => {
            loans = await api.get('/loans?scope=all');
            draw();
        });

        draw();
    }
};
