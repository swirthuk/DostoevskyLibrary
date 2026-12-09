/**
 * Общие элементы интерфейса: иконки, сообщения, модальные окна,
 * уведомления, форматирование дат и обложки.
 */

const ICONS = {
    home: '<path d="M4 11l8-7 8 7v8a1 1 0 0 1-1 1h-4.5v-5.5h-5V20H5a1 1 0 0 1-1-1z"/>',
    catalog: '<rect x="4" y="4" width="7" height="7" rx="1.5"/><rect x="13" y="4" width="7" height="7" rx="1.5"/><rect x="4" y="13" width="7" height="7" rx="1.5"/><rect x="13" y="13" width="7" height="7" rx="1.5"/>',
    issue: '<path d="M4 12h11"/><path d="M11 8l4 4-4 4"/><path d="M19 4v16"/>',
    return: '<path d="M20 12H9"/><path d="M13 8l-4 4 4 4"/><path d="M5 4v16"/>',
    history: '<circle cx="12" cy="12" r="8"/><path d="M12 8v4l3 2"/>',
    copies: '<path d="M12 3l8 4-8 4-8-4z"/><path d="M4 12l8 4 8-4"/><path d="M4 17l8 4 8-4"/>',
    readers: '<circle cx="9" cy="8" r="3"/><path d="M3 20c0-3 2.7-5 6-5s6 2 6 5"/><circle cx="17" cy="9" r="2.4"/><path d="M15.5 15c3 0 5.5 1.7 5.5 4.5"/>',
    halls: '<path d="M6 20V5a1 1 0 0 1 1-1h10a1 1 0 0 1 1 1v15"/><path d="M4 20h16"/><circle cx="15" cy="12" r="0.9"/>',
    bell: '<path d="M6 9a6 6 0 0 1 12 0c0 5 2 6 2 6H4s2-1 2-6z"/><path d="M10 20a2 2 0 0 0 4 0"/>',
    search: '<circle cx="11" cy="11" r="6"/><path d="M16 16l4 4"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    refresh: '<path d="M4 12a8 8 0 1 0 2.5-5.8"/><path d="M4 4v4h4"/>',
    edit: '<path d="M4 20h4l10-10-4-4L4 16z"/><path d="M14 6l4 4"/>',
    trash: '<path d="M4 7h16"/><path d="M9 7V5h6v2"/><path d="M6 7l1 13h10l1-13"/>',
    close: '<path d="M6 6l12 12M18 6L6 18"/>',
    check: '<path d="M5 12l5 5L20 7"/>',
    alert: '<path d="M12 4l9 16H3z"/><path d="M12 10v4M12 17h.01"/>',
    logout: '<path d="M14 4h4a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1h-4"/><path d="M10 8l-4 4 4 4"/><path d="M6 12h9"/>',
    user: '<circle cx="12" cy="8" r="3.4"/><path d="M5 20c0-3.6 3.1-6 7-6s7 2.4 7 6"/>',
    book: '<path d="M5 5a2 2 0 0 1 2-2h12v18H7a2 2 0 0 1-2-2z"/><path d="M9 3v18"/>',
    menu: '<path d="M4 7h16M4 12h16M4 17h16"/>',
    chevron: '<path d="M9 6l6 6-6 6"/>'
};

/** SVG-иконка по имени. */
export function icon(name, size = 18) {
    const body = ICONS[name] || '';
    return `<svg class="icon" width="${size}" height="${size}" viewBox="0 0 24 24" aria-hidden="true">${body}</svg>`;
}

export function escapeHtml(value) {
    return String(value ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

/** 2026-12-08 → 08.12.2026; пусто → «—». */
export function fmtDate(value) {
    if (!value) {
        return '—';
    }
    const [year, month, day] = String(value).split('-');
    return day && month && year ? `${day}.${month}.${year}` : value;
}

/** Сегодняшняя дата в формате для <input type="date">. */
export function today() {
    const now = new Date();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');
    return `${now.getFullYear()}-${month}-${day}`;
}

export function plusDays(days) {
    const date = new Date();
    date.setDate(date.getDate() + days);
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${date.getFullYear()}-${month}-${day}`;
}

/** «Иванов Иван Иванович» → «ИИ». */
export function initials(name) {
    const parts = String(name || '').trim().split(/\s+/).filter(Boolean);
    return (parts[0]?.[0] || '') + (parts[1]?.[0] || '');
}

/* ------------------------------------------------------------ сообщения */

export function toast(message, kind = 'ok', title = '') {
    const root = document.getElementById('toastRoot');
    if (!root) {
        return;
    }
    const el = document.createElement('div');
    el.className = 'toast ' + kind;
    el.innerHTML = (title ? `<b>${escapeHtml(title)}</b>` : '') + escapeHtml(message);
    root.appendChild(el);
    setTimeout(() => el.remove(), 4200);
}

/* ------------------------------------------------------------ модальные окна */

function ensureRoot(id) {
    let root = document.getElementById(id);
    if (!root) {
        root = document.createElement('div');
        root.id = id;
        document.body.appendChild(root);
    }
    return root;
}

/**
 * Открывает модальное окно.
 * @returns {{el: HTMLElement, body: HTMLElement, footer: HTMLElement, close: Function}}
 */
export function openModal({ title, body = '', footer = '', wide = false }) {
    const root = ensureRoot('modalRoot');
    const backdrop = document.createElement('div');
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
        <div class="modal ${wide ? 'wide' : ''}" role="dialog" aria-modal="true">
            <div class="modal-head">
                <h3 class="modal-title">${escapeHtml(title)}</h3>
                <button class="icon-btn" type="button" data-close aria-label="Закрыть">${icon('close')}</button>
            </div>
            <div class="modal-body"></div>
            <div class="modal-foot"></div>
        </div>`;

    const bodyEl = backdrop.querySelector('.modal-body');
    const footerEl = backdrop.querySelector('.modal-foot');
    if (body instanceof Node) {
        bodyEl.appendChild(body);
    } else {
        bodyEl.innerHTML = body;
    }
    footerEl.innerHTML = footer;

    const close = () => backdrop.remove();
    backdrop.addEventListener('click', (event) => {
        if (event.target === backdrop) {
            close();
        }
    });
    backdrop.querySelector('[data-close]').addEventListener('click', close);
    document.addEventListener('keydown', function onEsc(event) {
        if (event.key === 'Escape') {
            close();
            document.removeEventListener('keydown', onEsc);
        }
    });

    root.appendChild(backdrop);
    return { el: backdrop, body: bodyEl, footer: footerEl, close };
}

/** Вопрос «да/нет». Возвращает Promise<boolean>. */
export function confirmDialog(message, { okLabel = 'Удалить', danger = true } = {}) {
    return new Promise((resolve) => {
        const modal = openModal({
            title: 'Подтверждение',
            body: `<p style="margin:0 0 8px">${escapeHtml(message)}</p>`,
            footer: `<button class="btn" data-no>Отмена</button>
                     <button class="btn ${danger ? 'btn-danger' : 'btn-primary'}" data-yes>${escapeHtml(okLabel)}</button>`
        });
        modal.footer.querySelector('[data-no]').addEventListener('click', () => {
            modal.close();
            resolve(false);
        });
        modal.footer.querySelector('[data-yes]').addEventListener('click', () => {
            modal.close();
            resolve(true);
        });
    });
}

/* ------------------------------------------------------------ уведомления */

const notices = [];
let unread = 0;
const noticeListeners = new Set();

export function notify(kind, title, text) {
    notices.unshift({ kind, title, text, at: new Date() });
    unread += 1;
    noticeListeners.forEach((listener) => listener());
}

export function allNotices() {
    return notices;
}

export function unreadCount() {
    return unread;
}

export function markNoticesRead() {
    if (unread !== 0) {
        unread = 0;
        noticeListeners.forEach((listener) => listener());
    }
}

export function onNotices(listener) {
    noticeListeners.add(listener);
    return () => noticeListeners.delete(listener);
}

/* ------------------------------------------------------------ обложки */

const coverVersions = new Map();

export function coverUrl(isbn) {
    const version = coverVersions.get(isbn);
    return `/api/covers/${encodeURIComponent(isbn)}${version ? `?v=${version}` : ''}`;
}

/** Сбрасывает кэш картинки после загрузки или удаления обложки. */
export function bumpCover(isbn) {
    coverVersions.set(isbn, Date.now());
}

/** Прячет битую картинку и показывает инициалы. */
export function bindCovers(root = document) {
    root.querySelectorAll('img.cover-img').forEach((img) => {
        img.addEventListener('error', () => {
            img.classList.add('hidden');
            const fallback = img.parentElement?.querySelector('.cover-fallback');
            if (fallback) {
                fallback.classList.remove('hidden');
            }
        }, { once: true });
    });
}

/* ------------------------------------------------------------ статусы */

export function copyStatusChip(status) {
    const map = {
        'Доступен': 'chip-ok',
        'Выдан': 'chip-issued',
        'Повреждён': 'chip-damaged',
        'Списан': 'chip-neutral'
    };
    return `<span class="chip ${map[status] || 'chip-neutral'}">${escapeHtml(status)}</span>`;
}

/** Статус выдачи: просрочена / выдана / возвращена. */
export function loanStatusChip(loan) {
    if (!loan.actualReturnDate) {
        const overdue = loan.plannedReturnDate && loan.plannedReturnDate < today();
        return overdue
            ? '<span class="chip chip-overdue">Просрочено</span>'
            : '<span class="chip chip-issued">Выдано</span>';
    }
    return '<span class="chip chip-returned">Возвращена</span>';
}

export function loader(text = 'Загрузка…') {
    return `<div class="loader"><div class="spinner"></div>${escapeHtml(text)}</div>`;
}

export function empty(text) {
    return `<div class="empty">${escapeHtml(text)}</div>`;
}
