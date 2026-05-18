// Central API helper
const API = {
    base: 'http://localhost:8080/api',

    _token() {
        return localStorage.getItem('token');
    },

    _headers() {
        const h = { 'Content-Type': 'application/json' };
        const t = this._token();
        if (t) h['Authorization'] = 'Bearer ' + t;
        return h;
    },

    async request(method, path, body) {
        const opts = { method, headers: this._headers() };
        if (body) opts.body = JSON.stringify(body);
        const res = await fetch(this.base + path, opts);
        const data = await res.json().catch(() => ({}));
        if (!res.ok) throw new Error(data.error || 'Request failed');
        return data;
    },

    get(path)         { return this.request('GET',    path); },
    post(path, body)  { return this.request('POST',   path, body); },
    put(path, body)   { return this.request('PUT',    path, body); },
    delete(path)      { return this.request('DELETE', path); },
};
