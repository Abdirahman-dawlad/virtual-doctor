(function () {
    const select = document.getElementById('accountType');
    const box = document.getElementById('doctorFields');
    if (!select || !box) return;
    function toggle() { box.classList.toggle('d-none', select.value !== 'DOCTOR'); }
    select.addEventListener('change', toggle);
    toggle();
})();
