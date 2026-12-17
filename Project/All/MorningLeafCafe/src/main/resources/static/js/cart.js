/* Cart actions without a full page reload (loaded by layouts/customer.html).
   Every form still works without JavaScript: on any problem the form is submitted the normal way. */
(function () {
    let toastTimer;

    function toast(message, isError) {
        let box = document.getElementById('cart-toast');
        if (!box) {
            box = document.createElement('div');
            box.id = 'cart-toast';
            box.setAttribute('role', 'status');
            document.body.appendChild(box);
        }
        box.textContent = message;
        box.classList.toggle('is-error', !!isError);
        requestAnimationFrame(() => box.classList.add('is-open'));
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => box.classList.remove('is-open'), isError ? 5000 : 2200);
    }

    function showCount(count) {
        const badge = document.getElementById('cart-badge');
        if (!badge) return;
        badge.textContent = count;
        badge.classList.toggle('hidden', count < 1);
        badge.classList.remove('cart-bump');
        void badge.offsetWidth; // restart the animation
        badge.classList.add('cart-bump');
    }

    function send(form) {
        return fetch(form.action, {
            method: 'POST',
            headers: {'X-Requested-With': 'fetch'},
            body: new URLSearchParams(new FormData(form))
        });
    }

    async function add(form) {
        const res = await send(form);
        if (!res.ok) throw new Error('add failed');
        const data = await res.json();
        if (data.needsConfirm) {
            form.submit(); // the cart belongs to another branch: the cart page asks what to do
            return;
        }
        if (data.ok) showCount(data.count);
        toast(data.message, !data.ok);
    }

    // Cart page: the server answers with the new cart page, only its content is replaced.
    async function refreshCart(form) {
        const res = await send(form);
        if (!res.ok) throw new Error('update failed');
        const page = new DOMParser().parseFromString(await res.text(), 'text/html');
        const next = page.querySelector('main');
        const badge = page.getElementById('cart-badge');
        if (!next || !badge) throw new Error('unexpected page');
        document.querySelector('main').replaceWith(next);
        showCount(Number(badge.textContent) || 0);
    }

    document.addEventListener('submit', async function (e) {
        const form = e.target;
        if (e.defaultPrevented || !form.action) return;
        const path = new URL(form.action, location.href).pathname;
        const action = /\/cart\/add$/.test(path) ? add : (/\/cart\/(update|remove)$/.test(path) ? refreshCart : null);
        if (!action) return;
        e.preventDefault();
        if (form.dataset.busy) return; // a double click must not add twice
        form.dataset.busy = '1';
        try {
            await action(form);
        } catch (err) {
            location.reload(); // e.g. the session expired: show the real state instead of sending the action twice
        } finally {
            delete form.dataset.busy;
        }
    });
})();
