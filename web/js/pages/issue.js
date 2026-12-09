/** Раздел «Выдача»: оформить выдачу экземпляра читателю. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { fillSelect, readerLabel } from './common.js';

export default {
    key: 'issue',
    icon: 'issue',
    navTitle: 'Выдача',
    title: 'Выдача книги',
    subtitle: 'Выберите читателя, свободный экземпляр и зал',
    roles: ['LIBRARIAN'],

    async render(host) {
        const [readers, halls] = await Promise.all([api.get('/readers'), api.get('/halls')]);

        host.innerHTML = `
            <section class="panel">
                <div class="panel-head"><h3>Новая выдача</h3></div>
                <div class="panel-body">
                    <div class="row" style="align-items:flex-end;gap:14px">
                        <label class="field" style="flex:1;min-width:240px;margin:0">
                            <span>Читатель</span>
                            <select class="select" id="readerSelect"></select>
                        </label>
                        <label class="field" style="flex:2;min-width:300px;margin:0">
                            <span>Экземпляр</span>
                            <select class="select" id="copySelect"></select>
                        </label>
                    </div>
                    <div class="row" style="align-items:flex-end;gap:14px;margin-top:14px">
                        <label class="field" style="flex:1;min-width:220px;margin:0">
                            <span>Зал выдачи</span>
                            <select class="select" id="hallSelect"></select>
                        </label>
                        <label class="field" style="width:180px;margin:0">
                            <span>Вернуть до</span>
                            <input class="input" type="date" id="plannedDate">
                        </label>
                    </div>
                    <div class="row" style="margin-top:18px">
                        <button class="btn btn-primary" id="issueBtn" type="button">
                            ${ui.icon('issue', 16)} Выдать книгу
                        </button>
                        <span class="muted small" id="hint"></span>
                    </div>
                    <p class="form-error" id="issueError" hidden style="margin-top:14px"></p>
                </div>
            </section>`;

        const readerSelect = host.querySelector('#readerSelect');
        const copySelect = host.querySelector('#copySelect');
        const hallSelect = host.querySelector('#hallSelect');
        const planned = host.querySelector('#plannedDate');
        const button = host.querySelector('#issueBtn');
        const hint = host.querySelector('#hint');
        const errorBox = host.querySelector('#issueError');

        fillSelect(readerSelect, readers, {
            value: (reader) => reader.readerId,
            label: readerLabel
        });
        fillSelect(hallSelect, halls, {
            value: (hall) => hall.hallId,
            label: (hall) => hall.name
        });

        planned.value = ui.plusDays(14);
        planned.min = ui.today();

        async function loadCopies() {
            const copies = await api.get('/copies');
            const available = copies.filter((copy) => copy.status === 'Доступен');
            fillSelect(copySelect, available, {
                value: (copy) => copy.copyId,
                label: (copy) => `${copy.inventoryNumber} — ${copy.bookTitle || copy.isbn}`
            });
            const empty = available.length === 0;
            button.disabled = empty;
            hint.textContent = empty
                ? 'Свободных экземпляров нет — сначала верните книги или добавьте экземпляры.'
                : `Свободных экземпляров: ${available.length}`;
        }

        button.addEventListener('click', async () => {
            errorBox.hidden = true;
            const readerId = Number(readerSelect.value);
            const copyId = Number(copySelect.value);
            const hallId = Number(hallSelect.value);

            if (!readerId || !copyId || !hallId) {
                errorBox.textContent = 'Выберите читателя, экземпляр и зал';
                errorBox.hidden = false;
                return;
            }

            button.disabled = true;
            try {
                await api.post('/loans', {
                    readerId,
                    copyId,
                    hallId,
                    plannedReturnDate: planned.value
                });
                const reader = readers.find((item) => item.readerId === readerId);
                const copy = copySelect.options[copySelect.selectedIndex].textContent;
                ui.toast('Книга выдана', 'ok', 'Выдача');
                ui.notify('ok', 'Выдача', `${copy} — ${reader?.fullName || 'читатель'}`);
                await loadCopies();
            } catch (error) {
                errorBox.textContent = error.message;
                errorBox.hidden = false;
            } finally {
                button.disabled = false;
            }
        });

        await loadCopies();
    }
};
