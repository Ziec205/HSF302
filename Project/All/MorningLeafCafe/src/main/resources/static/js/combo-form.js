(() => {
    const price = document.getElementById('comboPrice');
    const quantities = document.querySelectorAll('.combo-quantity');
    const format = value => new Intl.NumberFormat('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value);
    function update() {
        const original = Array.from(quantities).reduce((sum, input) => sum + (Number(input.value) || 0) * Number(input.dataset.price), 0);
        document.getElementById('original-total').textContent = format(original);
        document.getElementById('saving-total').textContent = format(Math.max(0, original - (Number(price.value) || 0)));
    }
    quantities.forEach(input => input.addEventListener('input', update));
    price.addEventListener('input', update);
    update();
})();
