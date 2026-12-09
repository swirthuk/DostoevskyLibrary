/** Раздел «Читатели»: поиск, регистрация, редактирование, история выдач. */

import { api } from '../api.js';
import * as ui from '../ui.js';
import { table } from './common.js';

const TYPES = ['Студент', 'Преподаватель', 'Сотрудник ВУЗа'];
const FORMS = ['Очная', 'Заочная', 'Очно-заочная'];

export default {
    key: 'readers',
    icon: 'readers',
    navTitle: 'Читатели',
    title: 'Читатели',
    subtitle: 'Карточки читателей и их выдачи',
    roles: ['LIBRARIAN'],

    async render(host) {
        let readers = await api.get('/readers');
        let query = '';

        host.innerHTML = `
            <div class="toolbar">
                <input class="input grow" id="search" type="search"
                       placeholder="Поиск по ФИО, логину, телефону или почте">
                <button class="btn btn-primary" id="add" type="button">
                    ${ui.icon('plus', 16)} Новый читатель
                </button>
            </div>
            <div class="muted small" id="counter" style="margin-bottom:10px"></div>
            <section class="panel"><div id="tableWrap"></div></section>`;

        const wrap = host.querySelector('#tableWrap');
        const counter = host.querySelector('#counter');

        const draw = () => {
            const value = query.trim().toLowerCase();
            const list = !value ? readers : readers.filter((reader) =>
                [reader.fullName, reader.login, reader.phone, reader.email]
                    .filter(Boolean)
                    .some((field) => String(field).toLowerCase().includes(value)));

            counter.textContent = `Найдено ${list.length} из ${readers.length} читателей`;

            const rows = list.map((reader) => `
                <tr>
                    <td>${ui.escapeHtml(reader.fullName)}</td>
                    <td>${ui.escapeHtml(reader.readerType || '—')}</td>
                    <td>${ui.escapeHtml(reader.phone || '—')}</td>
                    <td class="muted">${ui.escapeHtml(reader.login || 'без аккаунта')}</td>
                    <td>
                        <div class="actions">
                            <button class="btn btn-sm" data-loans="${reader.readerId}">Выдачи</button>
                            <button class="btn btn-sm" data-edit="${reader.readerId}">Изменить</button>
                        </div>
                    </td>
                </tr>`);

            wrap.innerHTML = table(
                ['ФИО', 'Категория', 'Телефон', 'Логин', 'Действия'],
                rows,
                'Читатели не найдены');

            wrap.querySelectorAll('[data-edit]').forEach((button) => {
                button.addEventListener('click', () => {
                    const reader = readers.find((item) => String(item.readerId) === button.dataset.edit);
                    if (reader) {
                        openForm(reader);
                    }
                });
            });

            wrap.querySelectorAll('[data-loans]').forEach((button) => {
                button.addEventListener('click', () => {
                    const reader = readers.find((item) => String(item.readerId) === button.dataset.loans);
                    if (reader) {
                        openLoans(reader);
                    }
                });
            });
        };

        host.querySelector('#search').addEventListener('input', (event) => {
            query = event.target.value;
            draw();
        });
        host.querySelector('#add').addEventListener('click', () => openForm(null));

        function openForm(reader) {
            const value = (field) => ui.escapeHtml(reader?.[field] ?? '');
            const body = `
                <form id="readerForm">
                    <label class="field">
                        <span>ФИО</span>
                        <input class="input" name="fullName" value="${value('fullName')}" required>
                    </label>
                    <div class="row" style="gap:12px">
                        <label class="field" style="flex:1">
                            <span>Категория</span>
                            <select class="select" name="readerType">
                                ${TYPES.map((type) => `<option ${reader?.readerType === type ? 'selected' : ''}>${type}</option>`).join('')}
                            </select>
                        </label>
                        <label class="field" style="flex:1">
                            <span>Форма обучения</span>
                            <select class="select" name="studyForm">
                                <option value="">—</option>
                                ${FORMS.map((form) => `<option ${reader?.studyForm === form ? 'selected' : ''}>${form}</option>`).join('')}
                            </select>
                        </label>
                    </div>
                    <label class="field">
                        <span>Номер студенческого</span>
                        <input class="input" name="studentTicket" value="${value('studentTicket')}">
                    </label>
                    <div class="row" style="gap:12px">
                        <label class="field" style="flex:1">
                            <span>Телефон</span>
                            <input class="input" name="phone" value="${value('phone')}">
                        </label>
                        <label class="field" style="flex:1">
                            <span>Электронная почта</span>
                            <input class="input" name="email" value="${value('email')}">
                        </label>
                    </div>
                    <div class="divider"></div>
                    <div class="row" style="gap:12px">
                        <label class="field" style="flex:1">
                            <span>Логин</span>
                            <input class="input" name="login" value="${value('login')}">
                        </label>
                        <label class="field" style="flex:1">
                            <span>${reader ? 'Новый пароль (не обязательно)' : 'Пароль'}</span>
                            <input class="input" name="password" type="password" autocomplete="new-password">
                        </label>
                    </div>
                    <p class="small muted" style="margin:0">Пустой логин и пароль — читатель без аккаунта.</p>
                    <p class="form-error" id="formError" hidden></p>
                </form>`;

            const modal = ui.openModal({
                title: reader ? 'Карточка читателя' : 'Новый читатель',
                body,
                footer: `<button class="btn" data-cancel>Отмена</button>
                         <button class="btn btn-primary" data-save>Сохранить</button>`
            });

            const form = modal.body.querySelector('#readerForm');
            const errorBox = modal.body.querySelector('#formError');
            const field = (name) => form.querySelector(`[name="${name}"]`).value.trim();

            modal.footer.querySelector('[data-cancel]').addEventListener('click', modal.close);
            modal.footer.querySelector('[data-save]').addEventListener('click', async () => {
                errorBox.hidden = true;
                const payload = {
                    fullName: field('fullName'),
                    readerType: field('readerType'),
                    studentTicket: field('studentTicket') || null,
                    studyForm: field('studyForm') || null,
                    phone: field('phone') || null,
                    email: field('email') || null,
                    login: field('login') || null
                };
                const password = field('password');

                if (!payload.fullName) {
                    errorBox.textContent = 'Укажите ФИО';
                    errorBox.hidden = false;
                    return;
                }

                try {
                    if (reader) {
                        await api.put('/readers/' + reader.readerId,
                            { reader: payload, newPassword: password || null });
                        ui.notify('ok', 'Читатели', `Изменены данные: ${payload.fullName}`);
                    } else {
                        await api.post('/readers',
                            { reader: payload, password: password || null });
                        ui.notify('ok', 'Читатели', `Зарегистрирован читатель ${payload.fullName}`);
                    }
                    ui.toast('Сохранено', 'ok', 'Читатели');
                    modal.close();
                    readers = await api.get('/readers');
                    draw();
                } catch (error) {
                    errorBox.textContent = error.message;
                    errorBox.hidden = false;
                }
            });
        }

        async function openLoans(reader) {
            const modal = ui.openModal({
                title: `Выдачи: ${reader.fullName}`,
                body: `<div id="loansBox">${ui.loader()}</div>`,
                wide: true
            });
            try {
                const loans = await api.get('/loans?readerId=' + reader.readerId);
                const rows = loans.map((loan) => `
                    <tr>
                        <td>${ui.escapeHtml(loan.bookTitle || '—')}</td>
                        <td>${ui.escapeHtml(loan.inventoryNumber || '—')}</td>
                        <td>${ui.fmtDate(loan.issueDate)}</td>
                        <td>${ui.fmtDate(loan.plannedReturnDate)}</td>
                        <td>${ui.fmtDate(loan.actualReturnDate)}</td>
                        <td>${ui.loanStatusChip(loan)}</td>
                    </tr>`);
                modal.body.querySelector('#loansBox').innerHTML = table(
                    ['Книга', 'Инв. номер', 'Выдана', 'Срок', 'Возвращена', 'Статус'],
                    rows,
                    'У читателя ещё не было выдач');
            } catch (error) {
                modal.body.querySelector('#loansBox').innerHTML =
                    `<div class="form-error">${ui.escapeHtml(error.message)}</div>`;
            }
        }

        draw();
    }
};
