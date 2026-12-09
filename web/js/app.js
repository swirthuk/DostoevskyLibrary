/**
 * Каркас приложения: меню, шапка, уведомления и переключение разделов.
 * Раздел — отдельный модуль в папке pages.
 */

import { api, auth } from './api.js';
import * as ui from './ui.js';
import { pagesForRole } from './pages/index.js';

const ROLE_TITLES = { LIBRARIAN: 'Библиотекарь', READER: 'Читатель' };

const els = {
    nav: document.getElementById('nav'),
    sidebar: document.getElementById('sidebar'),
    userChip: document.getElementById('userChip'),
    bell: document.getElementById('bellBtn'),
    search: document.getElementById('globalSearch'),
    menu: document.getElementById('menuBtn'),
    title: document.getElementById('pageTitle'),
    subtitle: document.getElementById('pageSub'),
    content: document.getElementById('content')
};

const state = { user: null };
let pages = [];
let noticesPopover = null;
let profilePopover = null;

boot();

async function boot() {
    if (!auth.token()) {
        location.replace('/index.html');
        return;
    }
    try {
        state.user = await api.me();
        auth.saveUser(state.user);
    } catch (error) {
        auth.clear();
        location.replace('/index.html');
        return;
    }

    pages = pagesForRole(state.user.role);
    els.menu.innerHTML = ui.icon('menu');
    els.bell.innerHTML = ui.icon('bell');

    renderNav();
    renderUser();
    bindTopbar();

    window.addEventListener('hashchange', route);
    route();
}

/* ------------------------------------------------------------ меню */

function renderNav() {
    els.nav.innerHTML = pages.map((page) => `
        <button class="nav-item" type="button" data-key="${page.key}">
            ${ui.icon(page.icon || 'catalog')}
            <span>${ui.escapeHtml(page.navTitle || page.title)}</span>
        </button>`).join('');

    els.nav.querySelectorAll('.nav-item').forEach((button) => {
        button.addEventListener('click', () => {
            location.hash = '#/' + button.dataset.key;
        });
    });
}

function renderUser() {
    const name = state.user.displayName || state.user.login;

    els.userChip.innerHTML = `
        <div class="avatar">${ui.escapeHtml(ui.initials(name))}</div>
        <span class="user-name">${ui.escapeHtml(name)}</span>
        ${ui.icon('chevron', 14)}`;

    els.userChip.setAttribute('role', 'button');
    els.userChip.setAttribute('tabindex', '0');
    els.userChip.setAttribute('aria-haspopup', 'true');
    els.userChip.addEventListener('click', (event) => {
        event.stopPropagation();
        toggleProfile();
    });
    els.userChip.addEventListener('keydown', (event) => {
        if (event.key === 'Enter' || event.key === ' ') {
            event.preventDefault();
            toggleProfile();
        }
    });
}

/** Плашка пользователя: по клику — кто вошёл и кнопка выхода. */
function toggleProfile() {
    if (profilePopover) {
        profilePopover.remove();
        profilePopover = null;
        return;
    }
    closeNotices();

    const name = state.user.displayName || state.user.login;
    const role = ROLE_TITLES[state.user.role] || '';

    profilePopover = document.createElement('div');
    profilePopover.className = 'popover profile-popover';
    profilePopover.innerHTML = `
        <div class="profile-head">
            <div class="avatar">${ui.escapeHtml(ui.initials(name))}</div>
            <div style="min-width:0">
                <div class="user-name">${ui.escapeHtml(name)}</div>
                <div class="user-role">${ui.escapeHtml(role)}</div>
                <div class="small muted">${ui.escapeHtml(state.user.login || '')}</div>
            </div>
        </div>
        <button class="profile-action" type="button" id="logoutBtn">
            ${ui.icon('logout', 17)} Выйти из аккаунта
        </button>`;

    document.body.appendChild(profilePopover);
    const rect = els.userChip.getBoundingClientRect();
    profilePopover.style.top = `${rect.bottom + 8}px`;
    profilePopover.style.right = `${Math.max(12, window.innerWidth - rect.right)}px`;

    profilePopover.querySelector('#logoutBtn').addEventListener('click', logout);

    setTimeout(() => {
        document.addEventListener('click', function close(event) {
            if (!profilePopover || profilePopover.contains(event.target)) {
                return;
            }
            profilePopover.remove();
            profilePopover = null;
            document.removeEventListener('click', close);
        });
    }, 0);
}

function closeNotices() {
    if (noticesPopover) {
        noticesPopover.remove();
        noticesPopover = null;
    }
}

function closeProfile() {
    if (profilePopover) {
        profilePopover.remove();
        profilePopover = null;
    }
}

async function logout() {
    try {
        await api.logout();
    } catch (ignored) {
        // даже если сервер недоступен, выходим локально
    }
    auth.clear();
    location.replace('/index.html');
}

/* ------------------------------------------------------------ шапка */

function bindTopbar() {
    els.menu.addEventListener('click', () => els.sidebar.classList.toggle('open'));

    els.search.addEventListener('keydown', (event) => {
        if (event.key !== 'Enter') {
            return;
        }
        const query = els.search.value.trim();
        const target = state.user.role === 'LIBRARIAN' ? 'catalog' : 'reader-catalog';
        location.hash = `#/${target}` + (query ? `?q=${encodeURIComponent(query)}` : '');
    });

    els.bell.addEventListener('click', toggleNotices);
    ui.onNotices(renderBadge);
    renderBadge();
}

function renderBadge() {
    const count = ui.unreadCount();
    els.bell.innerHTML = ui.icon('bell') +
        (count ? `<span class="badge-dot">${count}</span>` : '');
}

function toggleNotices() {
    if (noticesPopover) {
        noticesPopover.remove();
        noticesPopover = null;
        return;
    }
    closeProfile();

    const items = ui.allNotices();
    noticesPopover = document.createElement('div');
    noticesPopover.className = 'popover';
    noticesPopover.innerHTML = `
        <div class="popover-head">Уведомления</div>
        <div class="popover-list">
            ${items.length ? items.map(noticeRow).join('') : '<div class="empty">Пока пусто.<br>Здесь появятся выдачи, возвраты и изменения.</div>'}
        </div>`;

    document.body.appendChild(noticesPopover);
    const rect = els.bell.getBoundingClientRect();
    noticesPopover.style.top = `${rect.bottom + 8}px`;
    noticesPopover.style.right = `${Math.max(12, window.innerWidth - rect.right)}px`;

    ui.markNoticesRead();
    renderBadge();

    setTimeout(() => {
        document.addEventListener('click', function close(event) {
            if (!noticesPopover || noticesPopover.contains(event.target) || event.target === els.bell) {
                return;
            }
            noticesPopover.remove();
            noticesPopover = null;
            document.removeEventListener('click', close);
        });
    }, 0);
}

function noticeRow(notice) {
    const time = notice.at.toLocaleTimeString('ru-RU', { hour: '2-digit', minute: '2-digit' });
    return `<div class="notice ${notice.kind}">
        <span class="notice-dot"></span>
        <div>
            <div class="notice-title">${ui.escapeHtml(notice.title)}</div>
            <div class="notice-text">${ui.escapeHtml(notice.text)}</div>
            <div class="notice-time">${time}</div>
        </div>
    </div>`;
}

/* ------------------------------------------------------------ разделы */

function route() {
    const raw = location.hash.replace(/^#\/?/, '');
    const [key, queryString] = raw.split('?');
    const params = new URLSearchParams(queryString || '');
    const page = pages.find((item) => item.key === key) || pages[0];

    if (!page) {
        els.content.innerHTML = ui.empty('Нет доступных разделов');
        return;
    }
    if (key !== page.key) {
        history.replaceState(null, '', '#/' + page.key);
    }

    els.title.textContent = page.title;
    els.subtitle.textContent = typeof page.subtitle === 'function'
        ? page.subtitle(state.user)
        : (page.subtitle || '');
    els.nav.querySelectorAll('.nav-item').forEach((button) => {
        button.classList.toggle('active', button.dataset.key === page.key);
    });
    els.sidebar.classList.remove('open');
    document.title = `${page.title} — Библиотека им. Ф. М. Достоевского`;

    // Каждый раздел рисует в свой контейнер: если пользователь быстро
    // переключился, устаревший ответ сервера уже никому не помешает.
    els.content.innerHTML = '';
    const host = document.createElement('div');
    host.innerHTML = ui.loader();
    els.content.appendChild(host);

    Promise.resolve()
        .then(() => page.render(host, { user: state.user, params }))
        .catch((error) => {
            host.innerHTML = `<div class="form-error">${ui.escapeHtml(error.message || 'Не удалось загрузить раздел')}</div>`;
        });
}
