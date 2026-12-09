/**
 * Экран входа и регистрации (index.html).
 */

import { api, auth, ApiError } from './api.js';
import { toast } from './ui.js';

const loginForm = document.getElementById('loginForm');
const registerForm = document.getElementById('registerForm');
const loginError = document.getElementById('loginError');
const registerError = document.getElementById('registerError');
const registerOk = document.getElementById('registerOk');
const loginSubmit = document.getElementById('loginSubmit');
const registerSubmit = document.getElementById('registerSubmit');
const loginHint = document.getElementById('loginHint');
const studentRow = document.getElementById('studentRow');

/* Если вход уже сохранён — сразу в приложение. */
(async () => {
    if (!auth.token()) {
        return;
    }
    try {
        await api.me();
        location.replace('/app.html');
    } catch (error) {
        auth.clear();
    }
})();

/* Переключение вкладок. */
document.querySelectorAll('.tab').forEach((tab) => {
    tab.addEventListener('click', () => {
        document.querySelectorAll('.tab').forEach((other) => other.classList.toggle('active', other === tab));
        const isLogin = tab.dataset.tab === 'login';
        loginForm.hidden = !isLogin;
        registerForm.hidden = isLogin;
        loginError.hidden = true;
        registerError.hidden = true;
        registerOk.hidden = true;
    });
});

function showError(element, message) {
    element.textContent = message;
    element.hidden = false;
}

function hideError(element) {
    element.hidden = true;
}

/* ------------------------------------------------------------ вход */

loginForm.addEventListener('submit', async (event) => {
    event.preventDefault();
    hideError(loginError);

    const login = loginForm.login.value.trim();
    const password = loginForm.password.value;
    const remember = loginForm.remember.checked;

    if (!login || !password) {
        showError(loginError, 'Введите логин и пароль');
        return;
    }

    loginSubmit.disabled = true;
    loginSubmit.textContent = 'Проверяем…';
    try {
        const response = await api.login(login, password);
        auth.save(response.token, response.user, remember);
        location.replace('/app.html');
    } catch (error) {
        showError(loginError, error instanceof ApiError ? error.message : 'Не удалось войти');
        loginForm.password.value = '';
    } finally {
        loginSubmit.disabled = false;
        loginSubmit.textContent = 'Войти';
    }
});

/* ------------------------------------------------------------ регистрация */

registerForm.readerType.addEventListener('change', () => {
    studentRow.hidden = registerForm.readerType.value !== 'Студент';
});
studentRow.hidden = registerForm.readerType.value !== 'Студент';

let loginAvailable = null;

registerForm.login.addEventListener('blur', async () => {
    const login = registerForm.login.value.trim();
    if (login.length < 3) {
        loginHint.textContent = 'Минимум 3 символа';
        loginHint.style.color = '';
        loginAvailable = null;
        return;
    }
    try {
        const data = await api.get('/readers/login-available?login=' + encodeURIComponent(login));
        loginAvailable = data.available;
        loginHint.textContent = data.available ? 'Логин свободен' : 'Логин уже занят';
        loginHint.style.color = data.available ? 'var(--accent)' : 'var(--alert)';
    } catch (error) {
        loginAvailable = null;
    }
});

registerForm.addEventListener('submit', async (event) => {
    event.preventDefault();
    hideError(registerError);
    registerOk.hidden = true;

    const form = registerForm;
    const readerType = form.readerType.value;
    const reader = {
        fullName: form.fullName.value.trim(),
        readerType,
        studentTicket: readerType === 'Студент' ? form.studentTicket.value.trim() : null,
        studyForm: readerType === 'Студент' ? form.studyForm.value : null,
        phone: form.phone.value.trim() || null,
        email: form.email.value.trim() || null,
        login: form.login.value.trim()
    };
    const password = form.password.value;

    if (!reader.fullName) {
        showError(registerError, 'Укажите ФИО');
        return;
    }
    if (readerType === 'Студент' && !reader.studentTicket) {
        showError(registerError, 'Для студента нужен номер студенческого билета');
        return;
    }
    if (reader.login.length < 3) {
        showError(registerError, 'Логин должен быть не короче 3 символов');
        return;
    }
    if (password.length < 6) {
        showError(registerError, 'Пароль должен быть не короче 6 символов');
        return;
    }
    if (loginAvailable === false) {
        showError(registerError, 'Логин «' + reader.login + '» уже занят');
        return;
    }

    registerSubmit.disabled = true;
    registerSubmit.textContent = 'Создаём…';
    try {
        await api.post('/readers/register', { reader, password });
        toast('Аккаунт создан, войдите с этим логином', 'ok', 'Регистрация');
        registerForm.reset();
        document.querySelector('.tab[data-tab="login"]').click();
        loginForm.login.value = reader.login;
        loginForm.password.focus();
    } catch (error) {
        showError(registerError, error instanceof ApiError ? error.message : 'Не удалось зарегистрироваться');
    } finally {
        registerSubmit.disabled = false;
        registerSubmit.textContent = 'Создать аккаунт';
    }
});
