// FR-15: data-confirm taşıyan formlar gönderilmeden önce kullanıcıdan onay ister.
document.addEventListener('submit', function (event) {
    const message = event.target.dataset.confirm;
    if (message && !window.confirm(message)) {
        event.preventDefault();
    }
});
