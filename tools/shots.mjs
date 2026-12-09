/**
 * Снимки сайта через Edge в headless-режиме и протокол DevTools (CDP).
 *
 * Запуск:  node tools/shots.mjs librarian
 *          node tools/shots.mjs reader
 *
 * Скрипт сам поднимает Edge, входит в систему через API (токен кладётся
 * в localStorage, как это делает сайт), проходит по разделам и сохраняет PNG
 * в build/screenshots. Никаких зависимостей, кроме Node 22+.
 */

import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const EDGE = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const BASE = 'http://127.0.0.1:8080';
const PORT = 9222;
const OUT = path.resolve('build/screenshots');
const role = process.argv[2] === 'reader' ? 'reader' : 'librarian';

const CREDENTIALS = role === 'reader'
    ? { login: 'ivanov', password: 'reader123' }
    : { login: 'admin', password: 'admin123' };

const SECTIONS = role === 'reader'
    ? [['home', '#/home'], ['reader-catalog', '#/reader-catalog']]
    : [['overview', '#/overview'], ['catalog', '#/catalog'], ['copies', '#/copies'],
       ['issue', '#/issue'], ['return', '#/return'], ['history', '#/history'],
       ['readers', '#/readers'], ['halls', '#/halls']];

fs.mkdirSync(OUT, { recursive: true });
const profile = path.resolve(`build/edge-profile-${role}`);
fs.rmSync(profile, { recursive: true, force: true });

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

const edge = spawn(EDGE, [
    '--headless=new',
    `--remote-debugging-port=${PORT}`,
    `--user-data-dir=${profile}`,
    '--no-first-run',
    '--no-default-browser-check',
    '--disable-gpu',
    '--hide-scrollbars',
    '--force-device-scale-factor=1',
    'about:blank'
], { stdio: 'ignore' });

const problems = [];

async function waitForDevtools() {
    for (let attempt = 0; attempt < 80; attempt += 1) {
        try {
            const response = await fetch(`http://127.0.0.1:${PORT}/json/version`);
            if (response.ok) {
                return;
            }
        } catch (ignored) {
            // Edge ещё не поднял порт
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

socket.onmessage = (event) => {
    const message = JSON.parse(event.data);
    if (message.id && pending.has(message.id)) {
        const { resolve, reject } = pending.get(message.id);
        pending.delete(message.id);
        if (message.error) {
            reject(new Error(message.error.message));
        } else {
            resolve(message.result);
        }
        return;
    }
    if (message.method === 'Runtime.exceptionThrown') {
        problems.push('JS: ' + (message.params.exceptionDetails.exception?.description
            || message.params.exceptionDetails.text));
    }
    if (message.method === 'Log.entryAdded' && message.params.entry.level === 'error') {
        problems.push('LOG: ' + message.params.entry.text);
    }
};

function send(method, params = {}) {
    const id = nextId++;
    socket.send(JSON.stringify({ id, method, params }));
    return new Promise((resolve, reject) => pending.set(id, { resolve, reject }));
}

async function evaluate(expression, awaitPromise = false) {
    const result = await send('Runtime.evaluate', {
        expression,
        awaitPromise,
        returnByValue: true
    });
    if (result.exceptionDetails) {
        throw new Error(result.exceptionDetails.text + ' ' + (result.exceptionDetails.exception?.description || ''));
    }
    return result.result.value;
}

async function shot(name) {
    await evaluate('document.fonts.ready.then(() => true)', true);
    await sleep(700);
    const { data } = await send('Page.captureScreenshot', { format: 'png' });
    fs.writeFileSync(path.join(OUT, `web-${name}.png`), Buffer.from(data, 'base64'));
    console.log('SNAP web-' + name);
}

await send('Page.enable');
await send('Runtime.enable');
await send('Log.enable');
await send('Emulation.setDeviceMetricsOverride', {
    width: 1440, height: 900, deviceScaleFactor: 1, mobile: false
});

/* Экран входа — до авторизации. */
await send('Page.navigate', { url: BASE + '/' });
await sleep(1200);
await shot('login');

/* Входим так же, как это делает форма: получаем токен и кладём в localStorage. */
const loginResult = await evaluate(`(async () => {
    const response = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(${JSON.stringify(CREDENTIALS)})
    });
    if (!response.ok) {
        return 'HTTP ' + response.status;
    }
    const data = await response.json();
    localStorage.setItem('dostoevsky.token', data.token);
    localStorage.setItem('dostoevsky.user', JSON.stringify(data.user));
    return data.user.role;
})()`, true);

if (loginResult !== 'LIBRARIAN' && loginResult !== 'READER') {
    throw new Error('Не удалось войти: ' + loginResult);
}

await send('Page.navigate', { url: BASE + '/app.html' });
await sleep(1500);

for (const [name, hash] of SECTIONS) {
    await evaluate(`location.hash = ${JSON.stringify(hash)}`);
    await sleep(1200);
    await shot(name);
}

/* Плашка пользователя: по клику показывается имя, роль и «Выйти». */
await evaluate(`document.querySelector('#userChip').click()`);
await sleep(600);
await shot('profile');
await evaluate(`document.querySelector('#userChip').click()`);
await sleep(300);

/* Карточка книги — открываем первую карточку в каталоге. */
await evaluate(`location.hash = '#/${role === 'reader' ? 'reader-catalog' : 'catalog'}'`);
await sleep(1200);
const opened = await evaluate(`(() => {
    const node = document.querySelector('.book-card') || document.querySelector('.title-link');
    if (!node) return false;
    node.click();
    return true;
})()`);
if (opened) {
    await sleep(1400);
    await shot('book-card');
}

const report = problems.length ? problems.join('\n') : 'ОШИБОК НЕТ';
console.log('--- консоль браузера ---');
console.log(report);

socket.close();
edge.kill();
process.exit(problems.length ? 1 : 0);
