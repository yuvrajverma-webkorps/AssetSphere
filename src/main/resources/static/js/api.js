(() => {
    const API_BASE = document.querySelector('meta[name="api-base"]')?.content || '/api/v1';
    const mutating = new Set(['POST', 'PUT', 'PATCH', 'DELETE']);
    const authPaths = new Set(['/auth/login', '/auth/register', '/auth/refresh', '/auth/logout', '/auth/forgot-password', '/auth/reset-password']);

    function cookie(name) {
        const prefix = `${name}=`;
        const part = document.cookie.split('; ').find(item => item.startsWith(prefix));
        if (!part) return '';
        try {
            return decodeURIComponent(part.slice(prefix.length));
        } catch {
            return part.slice(prefix.length);
        }
    }

    function urlFor(path, query) {
        const base = path.startsWith('/export/') ? path : `${API_BASE}${path.startsWith('/') ? path : `/${path}`}`;
        if (!query) return base;
        const params = new URLSearchParams();
        Object.entries(query).forEach(([key, value]) => {
            if (value !== undefined && value !== null && value !== '') params.set(key, String(value));
        });
        const suffix = params.toString();
        return suffix ? `${base}?${suffix}` : base;
    }

    async function csrfToken() {
        const existing = cookie('XSRF-TOKEN');
        if (existing) return existing;
        const response = await fetch(`${API_BASE}/csrf`, {
            credentials: 'same-origin',
            headers: {Accept: 'application/json'}
        });
        if (!response.ok) throw new Error('Could not establish a secure request. Reload this page and try again.');
        const result = await response.json();
        return cookie('XSRF-TOKEN') || result.token || '';
    }

    async function parse(response) {
        if (response.status === 204) return null;
        const contentType = response.headers.get('content-type') || '';
        if (contentType.includes('application/json')) return response.json();
        const text = await response.text();
        return text ? {message: text} : null;
    }

    function errorMessage(body, status) {
        if (Array.isArray(body?.errors) && body.errors.length) {
            return body.errors.map(item => `${item.field ? `${item.field}: ` : ''}${item.message}`).join(' · ');
        }
        if (body?.message) return body.message;
        if (body?.error) return body.error;
        if (status === 401) return 'Your session has ended. Sign in again.';
        if (status === 403) return 'Your account does not have permission to do that.';
        if (status === 404) return 'That record could not be found.';
        if (status === 409) return 'That change conflicts with existing data.';
        return `The request could not be completed (${status}).`;
    }

    async function request(path, options = {}, retry = false) {
        const method = (options.method || 'GET').toUpperCase();
        const headers = new Headers(options.headers || {});
        headers.set('Accept', 'application/json');
        let body = options.body;
        if (body !== undefined && body !== null && !(body instanceof FormData) && typeof body !== 'string') {
            headers.set('Content-Type', 'application/json');
            body = JSON.stringify(body);
        }
        if (mutating.has(method) && !headers.has('X-XSRF-TOKEN')) headers.set('X-XSRF-TOKEN', await csrfToken());

        let response;
        try {
            response = await fetch(urlFor(path, options.query), {method, headers, body, credentials: 'same-origin'});
        } catch (error) {
            throw new Error('Could not reach AssetSphere. Check that the application is running and try again.');
        }
        const payload = await parse(response);
        if (response.status === 401 && !retry && !authPaths.has(path)) {
            try {
                await request('/auth/refresh', {method: 'POST', body: {}}, true);
                return request(path, options, true);
            } catch {
                window.dispatchEvent(new CustomEvent('assetsphere:session-expired'));
                throw new Error('Your session has ended. Sign in again.');
            }
        }
        if (!response.ok) throw new Error(errorMessage(payload, response.status));
        return payload;
    }

    async function download(path, filename) {
        let headers = new Headers();
        let response = await fetch(urlFor(path), {credentials: 'same-origin', headers});
        if (response.status === 401) {
            await request('/auth/refresh', {method: 'POST', body: {}}, true);
            response = await fetch(urlFor(path), {credentials: 'same-origin', headers});
        }
        if (!response.ok) throw new Error(errorMessage(await parse(response), response.status));
        const blob = await response.blob();
        const objectUrl = URL.createObjectURL(blob);
        const anchor = document.createElement('a');
        anchor.href = objectUrl;
        anchor.download = filename;
        document.body.append(anchor);
        anchor.click();
        anchor.remove();
        URL.revokeObjectURL(objectUrl);
    }

    const api = {
        request,
        get: (path, query) => request(path, {query}),
        post: (path, body = {}) => request(path, {method: 'POST', body}),
        put: (path, body) => request(path, {method: 'PUT', body}),
        patch: (path, body) => request(path, {method: 'PATCH', body}),
        delete: path => request(path, {method: 'DELETE'}),
        download,
        data: async (path, query) => {
            const result = await request(path, {query});
            return result && Object.prototype.hasOwnProperty.call(result, 'data') ? result.data : result;
        }
    };
    window.AssetSphereApi = api;
})();
