/** Раздел «Залы»: места выдачи и возврата. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { table } from './common.js';

export default {
    key: 'halls',
    icon: 'halls',
    navTitle: 'Залы',
    title: 'Залы библиотеки',
    subtitle: 'Где выдают и принимают книги',
    roles: ['LIBRARIAN'],

    async render(host) {
        let halls = await api.get('/halls');

        host.innerHTML = `
            <div class="toolbar">
                <input class="input grow" id="name" placeholder="Название нового зала" style="max-width:420px">
                <button class="btn btn-primary" id="add" type="button">
                    ${ui.icon('plus', 16)} Добавить зал
                </button>
            </div>
            <section class="panel"><div id="tableWrap"></div></section>`;

        const wrap = host.querySelector('#tableWrap');

        const draw = () => {
            const rows = halls.map((hall) => `
                <tr>
                    <td><b>${ui.escapeHtml(hall.name)}</b></td>
                    <td>
                        <div class="actions">
                            <button class="btn btn-sm" data-rename="${hall.hallId}">Переименовать</button>
                            <button class="btn btn-sm btn-danger" data-del="${hall.hallId}">Удалить</button>
                        </div>
                    </td>
                </tr>`);

            wrap.innerHTML = table(['Зал', 'Действия'], rows, 'Залов пока нет');

            wrap.querySelectorAll('[data-rename]').forEach((button) => {
                button.addEventListener('click', () => {
                    const hall = halls.find((item) => String(item.hallId) === button.dataset.rename);
                    if (hall) {
                        openRename(hall);
                    }
                });
            });

            wrap.querySelectorAll('[data-del]').forEach((button) => {
                button.addEventListener('click', async () => {
                    const hall = halls.find((item) => String(item.hallId) === button.dataset.del);
                    if (!hall) {
                        return;
                    }
                    if (!await ui.confirmDialog(`Удалить зал «${hall.name}»?`)) {
                        return;
                    }
                    try {
                        await api.del('/halls/' + hall.hallId);
                        ui.notify('warn', 'Залы', `Удалён зал «${hall.name}»`);
                        ui.toast('Зал удалён', 'ok', 'Залы');
                        halls = await api.get('/halls');
                        draw();
                    } catch (error) {
                        ui.toast(error.message, 'error', 'Не удалось удалить зал');
                    }
                });
            });
        };

        function openRename(hall) {
            const body = `
                <label class="field">
                    <span>Новое название</span>
                    <input class="input" id="hallName" value="${ui.escapeHtml(hall.name)}">
                </label>
                <p class="form-error" id="renameError" hidden></p>`;

            const modal = ui.openModal({
                title: 'Переименовать зал',
                body,
                footer: `<button class="btn" data-cancel>Отмена</button>
                         <button class="btn btn-primary" data-save>Сохранить</button>`
            });

            modal.footer.querySelector('[data-cancel]').addEventListener('click', modal.close);
            modal.footer.querySelector('[data-save]').addEventListener('click', async () => {
                const name = modal.body.querySelector('#hallName').value.trim();
                try {
                    await api.put('/halls/' + hall.hallId, { name });
                    ui.notify('ok', 'Залы', `Зал «${hall.name}» переименован в «${name}»`);
                    ui.toast('Сохранено', 'ok', 'Залы');
                    modal.close();
                    halls = await api.get('/halls');
                    draw();
                } catch (error) {
                    const box = modal.body.querySelector('#renameError');
                    box.textContent = error.message;
                    box.hidden = false;
                }
            });
        }

        host.querySelector('#add').addEventListener('click', async () => {
            const input = host.querySelector('#name');
            const name = input.value.trim();
            if (!name) {
                ui.toast('Введите название зала', 'warn', 'Залы');
                input.focus();
                return;
            }
            try {
                await api.post('/halls', { name });
                ui.notify('ok', 'Залы', `Добавлен зал «${name}»`);
                ui.toast('Зал добавлен', 'ok', 'Залы');
                input.value = '';
                halls = await api.get('/halls');
                draw();
            } catch (error) {
                ui.toast(error.message, 'error', 'Не удалось добавить зал');
            }
        });

        host.querySelector('#name').addEventListener('keydown', (event) => {
            if (event.key === 'Enter') {
                host.querySelector('#add').click();
            }
        });

        draw();
    }
};
