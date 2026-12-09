/** Раздел «Возврат»: закрыть выдачу и вернуть экземпляр в фонд. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { fillSelect, table } from './common.js';

export default {
    key: 'return',
    icon: 'return',
    navTitle: 'Возврат',
    title: 'Возврат книги',
    subtitle: 'Выберите выдачу, зал возврата и состояние экземпляра',
    roles: ['LIBRARIAN'],

    async render(host) {
        const halls = await api.get('/halls');
        let loans = await api.get('/loans?scope=active');
        let selectedId = null;

        host.innerHTML = `
            <div class="toolbar">
                <button class="btn" id="refresh" type="button">${ui.icon('refresh', 16)} Обновить</button>
                <span class="muted small" id="counter"></span>
            </div>
            <section class="panel"><div id="loansWrap"></div></section>

            <section class="panel">
                <div class="panel-head"><h3>Оформление возврата</h3></div>
                <div class="panel-body">
                    <div class="row" style="align-items:flex-end;gap:14px">
                        <label class="field" style="flex:1;min-width:220px;margin:0">
                            <span>Зал возврата</span>
                            <select class="select" id="hallSelect"></select>
                        </label>
                        <label class="field" style="width:180px;margin:0">
                            <span>Дата возврата</span>
                            <input class="input" type="date" id="returnDate">
                        </label>
                        <label class="check" style="height:42px">
                            <input type="checkbox" id="damaged">
                            <span>Книга повреждена</span>
                        </label>
                    </div>
                    <div class="row" style="margin-top:18px">
                        <button class="btn btn-primary" id="returnBtn" type="button" disabled>
                            ${ui.icon('check', 16)} Оформить возврат
                        </button>
                        <span class="muted small" id="hint">Сначала выберите выдачу в таблице</span>
                    </div>
                    <p class="form-error" id="returnError" hidden style="margin-top:14px"></p>
                </div>
            </section>`;

        const wrap = host.querySelector('#loansWrap');
        const counter = host.querySelector('#counter');
        const button = host.querySelector('#returnBtn');
        const hint = host.querySelector('#hint');
        const errorBox = host.querySelector('#returnError');
        const hallSelect = host.querySelector('#hallSelect');
        const dateInput = host.querySelector('#returnDate');

        fillSelect(hallSelect, halls, {
            value: (hall) => hall.hallId,
            label: (hall) => hall.name
        });
        dateInput.value = ui.today();

        function draw() {
            counter.textContent = `Активных выдач: ${loans.length}`;

            const rows = loans.map((loan) => `
                <tr data-loan="${loan.loanId}" class="${loan.loanId === selectedId ? 'selected' : ''}">
                    <td>${ui.escapeHtml(loan.bookTitle || '—')}</td>
                    <td>${ui.escapeHtml(loan.inventoryNumber || '—')}</td>
                    <td>${ui.escapeHtml(loan.readerName || '—')}</td>
                    <td>${ui.fmtDate(loan.issueDate)}</td>
                    <td>${ui.fmtDate(loan.plannedReturnDate)}</td>
                    <td>${ui.loanStatusChip(loan)}</td>
                </tr>`);

            wrap.innerHTML = table(['Книга', 'Инвентарный номер', 'Читатель', 'Выдана', 'Срок', 'Статус'],
                rows, 'Активных выдач нет');

            wrap.querySelectorAll('tr[data-loan]').forEach((row) => {
                row.addEventListener('click', () => {
                    selectedId = Number(row.dataset.loan);
                    button.disabled = false;
                    hint.textContent = `Выбрана выдача №${selectedId}`;
                    draw();
                });
            });
        }

        host.querySelector('#refresh').addEventListener('click', async () => {
            loans = await api.get('/loans?scope=active');
            selectedId = null;
            button.disabled = true;
            hint.textContent = 'Сначала выберите выдачу в таблице';
            draw();
        });

        button.addEventListener('click', async () => {
            errorBox.hidden = true;
            const loan = loans.find((item) => item.loanId === selectedId);
            if (!loan) {
                return;
            }
            const damaged = host.querySelector('#damaged').checked;

            button.disabled = true;
            try {
                await api.post(`/loans/${loan.loanId}/return`, {
                    returnDate: dateInput.value,
                    returnHallId: Number(hallSelect.value),
                    damaged
                });
                ui.toast('Возврат оформлен', 'ok', 'Возврат');
                ui.notify(damaged ? 'warn' : 'ok',
                    damaged ? 'Возврат с повреждением' : 'Возврат',
                    `«${loan.bookTitle}» — ${loan.readerName}`);
                loans = await api.get('/loans?scope=active');
                selectedId = null;
                button.disabled = true;
                hint.textContent = 'Сначала выберите выдачу в таблице';
                host.querySelector('#damaged').checked = false;
                draw();
            } catch (error) {
                errorBox.textContent = error.message;
                errorBox.hidden = false;
            } finally {
                button.disabled = selectedId === null;
            }
        });

        draw();
    }
};
