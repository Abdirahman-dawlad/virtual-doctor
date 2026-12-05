(function () {
    'use strict';

    const token = document.querySelector('meta[name="_csrf"]')?.content;
    const header = document.querySelector('meta[name="_csrf_header"]')?.content;

    /** fetch() wrapper: sends the CSRF header, parses JSON and turns problem details into Errors. */
    window.api = async function (url, method = 'GET', body) {
        const headers = { 'Accept': 'application/json' };
        if (body !== undefined) headers['Content-Type'] = 'application/json';
        if (token && header && method !== 'GET') headers[header] = token;
        const res = await fetch(url, {
            method,
            headers,
            body: body !== undefined ? JSON.stringify(body) : undefined,
            credentials: 'same-origin'
        });
        let data = null;
        try { data = await res.json(); } catch (e) { /* empty body */ }
        if (!res.ok) {
            throw new Error((data && (data.detail || data.message)) || ('Request failed (' + res.status + ')'));
        }
        return data;
    };

    window.showMessage = function (el, text, type) {
        el.textContent = '';
        const div = document.createElement('div');
        div.className = 'alert alert-' + (type || 'danger');
        div.textContent = text;
        el.appendChild(div);
    };

    document.querySelectorAll('[data-cancel-appointment]').forEach(function (btn) {
        btn.addEventListener('click', async function () {
            if (!confirm('Cancel this appointment?')) return;
            try {
                await api('/api/appointments/' + btn.dataset.cancelAppointment + '/cancel', 'POST');
                location.reload();
            } catch (e) {
                alert(e.message);
            }
        });
    });
})();
