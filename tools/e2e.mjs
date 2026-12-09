/**
 * Сквозная проверка сайта в Edge (headless): вход через форму,
 * обход всех разделов, поиск ошибок на странице и в консоли браузера.
 *
 * Запуск: node tools/e2e.mjs
 * Требует запущенного сервера на http://localhost:8080
 */

import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const EDGE = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const BASE = 'http://127.0.0.1:8080';
const PORT = 9223;
const profile = path.resolve('build/edge-profile-e2e');
fs.rmSync(profile, { recursive: true, force: true });

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const edge = spawn(EDGE, [
    '--headless=new',
    `--remote-debugging-port=${PORT}`,
    `--user-data-dir=${profile}`,
    '--no-first-run', '--no-default-browser-check', '--disable-gpu', 'about:blank'
], { stdio: 'ignore' });

async function waitForDevtools() {
    for (let i = 0; i < 80; i += 1) {
        try {
            const response = await fetch(`http://127.0.0.1:${PORT}/json/version`);
            if (response.ok) {
                return;
            }
        } catch (ignored) {
            // ждём
        }
        await sleep(200);
    }
    throw new Error('Edge не открыл порт отладки');
}

await waitForDevtools();
const target = await fetch(`http://127.0.0.1:${PORT}/json/new?about:blank`, { method: 'PUT' })
    .then((response) => response.json());
const socket = new WebSocket(target.webSocketDebuggerUrl);
await new Promise((resolve) => { socket.onopen = resolve; });

let nextId = 1;
const pending = new Map();
const errors = [];

socket.onmessage = (event) => {
    const message = JSON.parse(event.data);
    if (message.id && pending.has(message.id)) {
        const { resolve, reject } = pending.get(message.id);
        pending.delete(message.id);
        message.error ? reject(new Error(message.error.message)) : resolve(message.result);
    } else if (message.method === 'Runtime.exceptionThrown') {
        errors.push(message.params.exceptionDetails.exception?.description || message.params.exceptionDetails.text);
    }
};

function send(method, params = {}) {
    const id = nextId++;
    socket.send(JSON.stringify({ id, method, params }));
    return new Promise((resolve, reject) => pending.set(id, { resolve, reject }));
}

async function evaluate(expression, awaitPromise = false) {
    const result = await send('Runtime.evaluate', { expression, awaitPromise, returnByValue: true });
    if (result.exceptionDetails) {
        throw new Error(result.exceptionDetails.text);
    }
    return result.result.value;
}

await send('Page.enable');
await send('Runtime.enable');

const results = [];
function check(name, ok, detail = '') {
    results.push({ name, ok, detail });
    console.log(`${ok ? 'ok  ' : 'FAIL'}  ${name}${detail ? '  — ' + detail : ''}`);
}

/* 1. Экран входа. */
await send('Page.navigate', { url: BASE + '/' });
await sleep(1500);
check('страница входа открывается', await evaluate('!!document.querySelector("#loginForm")'));

/* 2. Вход через форму (как настоящий пользователь). */
await evaluate(`(() => {
    const form = document.querySelector('#loginForm');
    form.login.value = 'admin';
    form.password.value = 'admin123';
    form.requestSubmit();
})()`);
await sleep(2500);
const loggedIn = await evaluate('location.pathname');
check('вход переводит в приложение', loggedIn === '/app.html', loggedIn);

/* 3. Обход разделов библиотекаря. */
const sections = ['overview', 'catalog', 'copies', 'issue', 'return', 'history', 'readers', 'halls'];
for (const section of sections) {
    await evaluate(`location.hash = '#/${section}'`);
    await sleep(1300);
    const state = await evaluate(`(() => {
        const error = document.querySelector('.content .form-error');
        const nav = document.querySelector('.nav-item.active');
        return {
            error: error ? error.textContent : null,
            active: nav ? nav.dataset.key : null,
            hasContent: document.querySelector('.content').children.length > 0
        };
    })()`);
    check(`раздел ${section}`, !state.error && state.active === section && state.hasContent,
        state.error || '');
}

/* 4. Поиск в каталоге. */
await evaluate(`location.hash = '#/catalog'`);
await sleep(1200);
const found = await evaluate(`(async () => {
    const input = document.querySelector('#search');
    input.value = 'Достоевский';
    input.dispatchEvent(new Event('input', { bubbles: true }));
    await new Promise((resolve) => setTimeout(resolve, 300));
    const counter = document.querySelector('#counter').textContent;
    return counter;
})()`, true);
check('поиск по каталогу работает', /из 22/.test(found), found);

/* 5. Выход через плашку пользователя. */
await evaluate(`document.querySelector('#userChip').click()`);
await sleep(600);
const hasLogout = await evaluate('!!document.querySelector("#logoutBtn")');
check('по клику на плашку появляется «Выйти»', hasLogout);

await evaluate(`document.querySelector('#logoutBtn').click()`);
await sleep(2000);
const afterLogout = await evaluate('location.pathname');
check('выход возвращает на экран входа', afterLogout === '/index.html' || afterLogout === '/', afterLogout);

console.log('');
if (errors.length) {
    console.log('Ошибки JavaScript:');
    errors.forEach((error) => console.log('  ' + error));
}
const failed = results.filter((item) => !item.ok).length;
console.log(failed === 0 && errors.length === 0
    ? 'ВСЕ ПРОВЕРКИ ПРОЙДЕНЫ'
    : `ПРОВАЛОВ: ${failed}, ошибок JS: ${errors.length}`);

socket.close();
edge.kill();
process.exit(failed === 0 && errors.length === 0 ? 0 : 1);
