(async function () {
    const box = document.getElementById('stats');
    if (!box) return;
    try {
        const s = await api('/api/admin/stats');
        document.getElementById('st-total').textContent = s.totalAppointments;
        document.getElementById('st-revenue').textContent = Number(s.revenue).toFixed(2) + ' EUR';
        document.getElementById('st-patients').textContent = s.patients;
        document.getElementById('st-doctors').textContent = s.activeDoctors;
        document.getElementById('st-pending').textContent = s.pendingDoctors;
        const tbody = document.getElementById('st-status');
        tbody.textContent = '';
        Object.entries(s.appointmentsByStatus).forEach(function (entry) {
            const tr = document.createElement('tr');
            const k = document.createElement('td');
            k.textContent = entry[0].replace('_', ' ');
            const v = document.createElement('td');
            v.textContent = entry[1];
            tr.append(k, v);
            tbody.appendChild(tr);
        });
    } catch (e) {
        showMessage(box, e.message, 'danger');
    }
})();
