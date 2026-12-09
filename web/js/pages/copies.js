/** Раздел «Экземпляры»: физические тома, статусы и история. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { copyLabel, fillSelect, table } from './common.js';

const STATUSES = ['Доступен', 'Выдан', 'Повреждён', 'Списан'];

export default {
    key: 'copies',
    icon: 'copies',
    navTitle: 'Экземпляры',
    title: 'Экземпляры',
    subtitle: 'Инвентарные номера, статусы и история выдач',
    roles: ['LIBRARIAN'],

    async render(host) {
        let copies = await api.get('/copies');
        const books = await api.get('/books');
        let query = '';
        let status = '';

        host.innerHTML = `
            <div class="toolbar">
                <input class="input grow" id="search" type="search"
                       placeholder="Поиск по инвентарному номеру или названию">
                <select class="select" id="statusFilter" style="width:200px">
                    <option value="">Все статусы</option>
                    ${STATUSES.map((item) => `<option value="${item}">${item}</option>`).join('')}
                </select>
                <button class="btn btn-primary" id="add" type="button">
                    ${ui.icon('plus', 16)} Добавить экземпляр
                </button>
            </div>
            <div class="muted small" id="counter" style="margin-bottom:10px"></div>
            <section class="panel"><div id="tableWrap"></div></section>`;

        const wrap = host.querySelector('#tableWrap');
        const counter = host.querySelector('#counter');

        const draw = () => {
            const value = query.trim().toLowerCase();
            const list = copies.filter((copy) => {
                const matchesText = !value
                    || String(copy.inventoryNumber).toLowerCase().includes(value)
                    || String(copy.bookTitle || '').toLowerCase().includes(value)
                    || String(copy.isbn).includes(value);
                const matchesStatus = !status || copy.status === status;
                return matchesText && matchesStatus;
            });

            counter.textContent = `Показано ${list.length} из ${copies.length} экземпляров`;

            const rows = list.map((copy) => `
                <tr>
                    <td><b>${ui.escapeHtml(copy.inventoryNumber)}</b></td>
                    <td>${ui.escapeHtml(copy.bookTitle || '—')}</td>
                    <td class="muted">${ui.escapeHtml(copy.isbn)}</td>
                    <td>${ui.copyStatusChip(copy.status)}</td>
                    <td>
                        <div class="actions">
                            <button class="btn btn-sm" data-status="${copy.copyId}">Статус</button>
                            <button class="btn btn-sm" data-history="${copy.copyId}">История</button>
                            <button class="btn btn-sm btn-danger" data-del="${copy.copyId}">Удалить</button>
                        </div>
                    </td>
                </tr>`);

            wrap.innerHTML = table(['Инвентарный номер', 'Книга', 'ISBN', 'Статус', 'Действия'],
                rows, 'Экземпляры не найдены');

            wrap.querySelectorAll('[data-status]').forEach((button) => {
                button.addEventListener('click', () => {
                    const copy = copies.find((item) => String(item.copyId) === button.dataset.status);
                    if (copy) {
                        openStatus(copy);
                    }
                });
            });

            wrap.querySelectorAll('[data-history]').forEach((button) => {
                button.addEventListener('click', () => {
                    const copy = copies.find((item) => String(item.copyId) === button.dataset.history);
                    if (copy) {
                        openHistory(copy);
                    }
                });
            });

            wrap.querySelectorAll('[data-del]').forEach((button) => {
                button.addEventListener('click', async () => {
                    const copy = copies.find((item) => String(item.copyId) === button.dataset.del);
                    if (!copy) {
                        return;
                    }
                    if (!await ui.confirmDialog(`Списать и удалить экземпляр ${copy.inventoryNumber}?`)) {
                        return;
                    }
                    try {
                        await api.del('/copies/' + copy.copyId);
                        ui.notify('warn', 'Экземпляры', `Удалён экземпляр ${copy.inventoryNumber}`);
                        ui.toast('Экземпляр удалён', 'ok', 'Экземпляры');
                        copies = await api.get('/copies');
                        draw();
                    } catch (error) {
                        ui.toast(error.message, 'error', 'Не удалось удалить');
                    }
                });
            });
        };

        host.querySelector('#search').addEventListener('input', (event) => {
            query = event.target.value;
            draw();
        });
        host.querySelector('#statusFilter').addEventListener('change', (event) => {
            status = event.target.value;
            draw();
        });
        host.querySelector('#add').addEventListener('click', () => openAdd());

        function openStatus(copy) {
            const body = `
                <p class="muted" style="margin:0 0 12px">
                    ${ui.escapeHtml(copy.bookTitle || '')} · ${ui.escapeHtml(copy.inventoryNumber)}
                </p>
                <label class="field">
                    <span>Новый статус</span>
                    <select class="select" id="newStatus">
                        ${STATUSES.map((item) => `<option ${item === copy.status ? 'selected' : ''}>${item}</option>`).join('')}
                    </select>
                </label>
                <p class="form-error" id="statusError" hidden></p>`;

            const modal = ui.openModal({
                title: 'Статус экземпляра',
                body,
                footer: `<button class="btn" data-cancel>Отмена</button>
                         <button class="btn btn-primary" data-save>Сохранить</button>`
            });

            modal.footer.querySelector('[data-cancel]').addEventListener('click', modal.close);
            modal.footer.querySelector('[data-save]').addEventListener('click', async () => {
                const next = modal.body.querySelector('#newStatus').value;
                try {
                    await api.put(`/copies/${copy.copyId}/status`, { status: next });
                    ui.notify('ok', 'Экземпляры',
                        `Статус ${copy.inventoryNumber} изменён на «${next}»`);
                    ui.toast('Статус изменён', 'ok', 'Экземпляры');
                    modal.close();
                    copies = await api.get('/copies');
                    draw();
                } catch (error) {
                    const box = modal.body.querySelector('#statusError');
                    box.textContent = error.message;
                    box.hidden = false;
                }
            });
        }

        async function openHistory(copy) {
            const body = `<div id="history">${ui.loader()}</div>`;
            const modal = ui.openModal({
                title: `История: ${copy.inventoryNumber}`,
                body,
                wide: true
            });
            try {
                const loans = await api.get('/loans?copyId=' + copy.copyId);
                const rows = loans.map((loan) => `
                    <tr>
                        <td>${ui.escapeHtml(loan.readerName || '—')}</td>
                        <td>${ui.fmtDate(loan.issueDate)}</td>
                        <td>${ui.fmtDate(loan.plannedReturnDate)}</td>
                        <td>${ui.fmtDate(loan.actualReturnDate)}</td>
                        <td>${ui.loanStatusChip(loan)}</td>
                    </tr>`);
                modal.body.querySelector('#history').innerHTML = table(
                    ['Читатель', 'Выдана', 'Срок', 'Возвращена', 'Статус'],
                    rows,
                    'Этот экземпляр ещё не выдавали');
            } catch (error) {
                modal.body.querySelector('#history').innerHTML =
                    `<div class="form-error">${ui.escapeHtml(error.message)}</div>`;
            }
        }

        function openAdd() {
            const body = `
                <label class="field">
                    <span>Книга</span>
                    <select class="select" id="bookSelect">
                        ${books.map((book) => `<option value="${ui.escapeHtml(book.isbn)}">
                            ${ui.escapeHtml(book.title)} — ${ui.escapeHtml(book.authorName || '')}
                        </option>`).join('')}
                    </select>
                </label>
                <label class="field">
                    <span>Инвентарный номер</span>
                    <input class="input" id="inventory" placeholder="INV-0045">
                </label>
                <label class="field">
                    <span>Статус</span>
                    <select class="select" id="newCopyStatus">
                        ${STATUSES.map((item) => `<option>${item}</option>`).join('')}
                    </select>
                </label>
                <p class="form-error" id="addError" hidden></p>`;

            const modal = ui.openModal({
                title: 'Новый экземпляр',
                body,
                footer: `<button class="btn" data-cancel>Отмена</button>
                         <button class="btn btn-primary" data-save>Добавить</button>`
            });

            modal.footer.querySelector('[data-cancel]').addEventListener('click', modal.close);
            modal.footer.querySelector('[data-save]').addEventListener('click', async () => {
                const inventoryNumber = modal.body.querySelector('#inventory').value.trim();
                if (!inventoryNumber) {
                    const box = modal.body.querySelector('#addError');
                    box.textContent = 'Укажите инвентарный номер';
                    box.hidden = false;
                    return;
                }
                try {
                    await api.post('/copies', {
                        isbn: modal.body.querySelector('#bookSelect').value,
                        inventoryNumber,
                        status: modal.body.querySelector('#newCopyStatus').value
                    });
                    ui.notify('ok', 'Экземпляры', `Добавлен экземпляр ${inventoryNumber}`);
                    ui.toast('Экземпляр добавлен', 'ok', 'Экземпляры');
                    modal.close();
                    copies = await api.get('/copies');
                    draw();
                } catch (error) {
                    const box = modal.body.querySelector('#addError');
                    box.textContent = error.message;
                    box.hidden = false;
                }
            });
        }

        draw();
    }
};
