/**
 * Работа с серверным API.
 *
 * Все запросы идут на /api (сервер отдаёт и сайт, и API с одного адреса).
 * Сервер выдаёт токен при входе; токен хранится в браузере и прикладывается
 * к каждому запросу заголовком Authorization.
 */

const TOKEN_KEY = 'dostoevsky.token';
const USER_KEY = 'dostoevsky.user';

/** Хранилище входа: localStorage — «запомнить», sessionStorage — до закрытия вкладки. */
export const auth = {
    token() {
        return localStorage.getItem(TOKEN_KEY) || sessionStorage.getItem(TOKEN_KEY);
    },
    user() {
        const raw = localStorage.getItem(USER_KEY) || sessionStorage.getItem(USER_KEY);
        try {
            return raw ? JSON.parse(raw) : null;
        } catch (e) {
            return null;
        }
    },
    save(token, user, remember) {
        this.clear();
        const storage = remember ? localStorage : sessionStorage;
        storage.setItem(TOKEN_KEY, token);
        storage.setItem(USER_KEY, JSON.stringify(user));
    },
    saveUser(user) {
        const storage = localStorage.getItem(TOKEN_KEY) ? localStorage : sessionStorage;
        storage.setItem(USER_KEY, JSON.stringify(user));
    },
    clear() {
        for (const storage of [localStorage, sessionStorage]) {
            storage.removeItem(TOKEN_KEY);
            storage.removeItem(USER_KEY);
        }
    }
};

/** Ошибка сервера: HTTP-код и текст, который можно показать пользователю. */
export class ApiError extends Error {
    constructor(status, message) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
    }
}

async function request(method, path, body) {
    const headers = { 'Accept': 'application/json' };
    const token = auth.token();
    if (token) {
        headers['Authorization'] = 'Bearer ' + token;
    }

    let payload;
    if (body !== undefined) {
        headers['Content-Type'] = 'application/json; charset=utf-8';
        payload = JSON.stringify(body);
    }

    let response;
    try {
        response = await fetch('/api' + path, { method, headers, body: payload });
    } catch (networkError) {
        throw new ApiError(0, 'Сервер недоступен. Проверьте, что он запущен.');
    }

    if (response.status === 401 && path !== '/auth/login') {
        auth.clear();
        if (location.pathname !== '/' && location.pathname !== '/index.html') {
            location.replace('/index.html');
        }
        throw new ApiError(401, 'Требуется вход в систему');
    }

    if (!response.ok) {
        let message = 'Ошибка ' + response.status;
        try {
            const data = await response.json();
            if (data && data.error) {
                message = data.error;
            }
        } catch (ignored) {
            // тело ответа не JSON — покажем сообщение по коду
        }
        throw new ApiError(response.status, message);
    }

    if (response.status === 204) {
        return null;
    }
    const text = await response.text();
    return text ? JSON.parse(text) : null;
}

export const api = {
    get: (path) => request('GET', path),
    post: (path, body) => request('POST', path, body),
    put: (path, body) => request('PUT', path, body),
    del: (path) => request('DELETE', path),

    login(login, password) {
        return request('POST', '/auth/login', { login, password });
    },
    logout() {
        return request('POST', '/auth/logout');
    },
    me() {
        return request('GET', '/auth/me');
    },

    /** Загрузка обложки: тело запроса — сам файл, имя — в заголовке. */
    async uploadCover(isbn, file) {
        const headers = {
            'Accept': 'application/json',
            'Content-Type': 'application/octet-stream',
            'X-File-Name': encodeURIComponent(file.name)
        };
        const token = auth.token();
        if (token) {
            headers['Authorization'] = 'Bearer ' + token;
        }
        let response;
        try {
            response = await fetch('/api/covers/' + encodeURIComponent(isbn), {
                method: 'POST',
                headers,
                body: file
            });
        } catch (networkError) {
            throw new ApiError(0, 'Сервер недоступен. Проверьте, что он запущен.');
        }
        if (!response.ok) {
            let message = 'Ошибка ' + response.status;
            try {
                const data = await response.json();
                if (data && data.error) {
                    message = data.error;
                }
            } catch (ignored) {
                // не JSON — оставим сообщение по коду
            }
            throw new ApiError(response.status, message);
        }
    }
};
