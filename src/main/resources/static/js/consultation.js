(function () {
    const form = document.getElementById('consultationForm');
    if (!form) return;

    const list = document.getElementById('prescriptions');
    const msg = document.getElementById('consultMsg');

    const itemHtml =
        '<div class="row g-2 mb-2 item-row">' +
        '<div class="col-md-3"><input class="form-control form-control-sm med" placeholder="Medication" required maxlength="150"></div>' +
        '<div class="col-md-2"><input class="form-control form-control-sm dose" placeholder="Dosage" required maxlength="100"></div>' +
        '<div class="col-md-3"><input class="form-control form-control-sm freq" placeholder="Frequency" required maxlength="100"></div>' +
        '<div class="col-md-2"><input type="number" min="1" max="365" class="form-control form-control-sm days" placeholder="Days" required></div>' +
        '<div class="col-md-2"><button type="button" class="btn btn-outline-danger btn-sm remove-item">Remove</button></div>' +
        '</div>';

    const rxHtml =
        '<div class="card mb-3 prescription"><div class="card-body">' +
        '<textarea class="form-control form-control-sm mb-2 instructions" rows="2" maxlength="1000" placeholder="Instructions for the patient (optional)"></textarea>' +
        '<div class="items"></div>' +
        '<button type="button" class="btn btn-outline-primary btn-sm add-item">+ Medication</button> ' +
        '<button type="button" class="btn btn-outline-danger btn-sm remove-rx">Remove prescription</button>' +
        '</div></div>';

    function addPrescription() {
        list.insertAdjacentHTML('beforeend', rxHtml);
        list.lastElementChild.querySelector('.items').insertAdjacentHTML('beforeend', itemHtml);
    }

    document.getElementById('addPrescription').addEventListener('click', addPrescription);

    list.addEventListener('click', function (e) {
        const t = e.target;
        const rx = t.closest('.prescription');
        if (t.classList.contains('add-item')) rx.querySelector('.items').insertAdjacentHTML('beforeend', itemHtml);
        else if (t.classList.contains('remove-item')) t.closest('.item-row').remove();
        else if (t.classList.contains('remove-rx')) rx.remove();
    });

    form.addEventListener('submit', async function (e) {
        e.preventDefault();
        const prescriptions = Array.from(list.querySelectorAll('.prescription')).map(function (p) {
            return {
                instructions: p.querySelector('.instructions').value,
                items: Array.from(p.querySelectorAll('.item-row')).map(function (r) {
                    return {
                        medication: r.querySelector('.med').value,
                        dosage: r.querySelector('.dose').value,
                        frequency: r.querySelector('.freq').value,
                        durationDays: Number(r.querySelector('.days').value)
                    };
                })
            };
        }).filter(function (p) { return p.items.length > 0; });

        try {
            await api('/api/consultations/' + form.dataset.appointmentId, 'POST', {
                notes: document.getElementById('notes').value,
                diagnosis: document.getElementById('diagnosis').value,
                prescriptions: prescriptions
            });
            window.location.href = '/doctor/dashboard?completed';
        } catch (err) {
            showMessage(msg, err.message, 'danger');
        }
    });
})();
