(() => {
    const dialog = document.getElementById('combo-confirm');
    let pending = null;
    document.querySelectorAll('.confirm-form').forEach(form => form.addEventListener('submit', event => {
        event.preventDefault(); pending = form;
        document.getElementById('confirm-message').textContent = form.dataset.message;
        dialog.showModal();
    }));
    document.getElementById('confirm-cancel').addEventListener('click', () => dialog.close());
    document.getElementById('confirm-accept').addEventListener('click', () => {
        if (!pending) return;
        const form = pending; pending = null; dialog.close(); form.submit();
    });
    dialog.addEventListener('close', () => { pending = null; });
})();
