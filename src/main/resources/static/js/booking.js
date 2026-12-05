(function () {
    const root = document.getElementById('booking');
    if (!root) return;

    const doctorId = root.dataset.doctorId;
    const dateInput = document.getElementById('date');
    const slotsBox = document.getElementById('slots');
    const form = document.getElementById('bookingForm');
    const msg = document.getElementById('bookingMsg');
    let selected = null;

    async function loadSlots() {
        selected = null;
        form.classList.add('d-none');
        msg.textContent = '';
        slotsBox.textContent = '';
        if (!dateInput.value) return;
        try {
            const slots = await api('/api/doctors/' + doctorId + '/slots?date=' + encodeURIComponent(dateInput.value));
            if (!slots || slots.length === 0) {
                const p = document.createElement('p');
                p.className = 'text-muted';
                p.textContent = 'No free slots on this day. Please try another date.';
                slotsBox.appendChild(p);
                return;
            }
            slots.forEach(function (time) {
                const b = document.createElement('button');
                b.type = 'button';
                b.className = 'btn btn-outline-primary btn-sm m-1';
                b.textContent = time;
                b.addEventListener('click', function () {
                    selected = time;
                    slotsBox.querySelectorAll('button').forEach(function (x) { x.classList.remove('active'); });
                    b.classList.add('active');
                    document.getElementById('selectedTime').textContent = dateInput.value + ' at ' + time;
                    form.classList.remove('d-none');
                });
                slotsBox.appendChild(b);
            });
        } catch (e) {
            showMessage(slotsBox, e.message, 'danger');
        }
    }

    dateInput.addEventListener('change', loadSlots);

    form.addEventListener('submit', async function (ev) {
        ev.preventDefault();
        if (!selected) return;
        const submit = form.querySelector('button[type=submit]');
        submit.disabled = true;
        try {
            const res = await api('/api/appointments', 'POST', {
                doctorId: Number(doctorId),
                startTime: dateInput.value + 'T' + selected + ':00',
                reason: form.elements.reason.value,
                paymentMethod: form.elements.paymentMethod.value
            });
            window.location.href = '/patient/appointments/' + res.id + '?booked';
        } catch (e) {
            showMessage(msg, e.message, 'danger');
            submit.disabled = false;
            loadSlots();
        }
    });
})();
