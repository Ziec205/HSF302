/* Menu and cart actions without a full page reload (loaded by layouts/customer.html).
   Every form and link still works without JavaScript. */
(function () {
    const MAX = 50;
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
        box.classList.toggle('above-bar', !!document.querySelector('#cart-bar:not(.hidden)'));
        requestAnimationFrame(() => box.classList.add('is-open'));
        clearTimeout(toastTimer);
        toastTimer = setTimeout(() => box.classList.remove('is-open'), isError ? 5000 : 2200);
    }

    function showCart(count, total) {
        const badge = document.getElementById('cart-badge');
        if (badge) {
            const changed = badge.textContent !== String(count);
            badge.textContent = count;
            badge.classList.toggle('hidden', count < 1);
            if (changed) {
                badge.classList.remove('cart-bump');
                void badge.offsetWidth; // restart the animation
                badge.classList.add('cart-bump');
            }
        }
        const bar = document.getElementById('cart-bar');
        if (bar) {
            bar.classList.toggle('hidden', count < 1);
            bar.querySelector('[data-cart-count]').textContent = count;
            if (total) bar.querySelector('[data-cart-total]').textContent = total;
        }
    }

    // One request at a time: two quick clicks on different dishes must not overwrite each other's cart.
    let queue = Promise.resolve();

    function post(url, data) {
        const run = () => fetch(url, {method: 'POST', headers: {'X-Requested-With': 'fetch'}, body: new URLSearchParams(data)})
            .then(res => {
                if (!res.ok || res.redirected) throw new Error('request failed');
                return res;
            });
        const result = queue.then(run);
        queue = result.catch(() => {});
        return result;
    }

    // The cart belongs to another branch: ask here instead of sending the customer to the cart page.
    function askToMove(data) {
        const dialog = document.getElementById('branch-dialog');
        if (!dialog || !dialog.showModal) return Promise.resolve(false);
        dialog.querySelector('[data-text]').textContent = 'Giỏ hàng đang có ' + data.itemCount + ' phần của ' + data.fromBranch
            + '. Chuyển sang ' + data.toBranch + ' để đặt tiếp?';
        const lost = dialog.querySelector('[data-lost]');
        lost.textContent = data.notSold.length ? 'Chi nhánh này không bán: ' + data.notSold.join(', ') + '. Các món này sẽ bị bỏ khỏi giỏ.' : '';
        lost.classList.toggle('hidden', !data.notSold.length);
        dialog.returnValue = '';
        dialog.showModal();
        return new Promise(resolve => dialog.addEventListener('close', () => resolve(dialog.returnValue === 'move'), {once: true}));
    }

    /* ---------- - n + on the menu ---------- */
    function paint(form, n) {
        form.querySelector('output').textContent = n;
        form.querySelector('[data-step="-1"]').disabled = n < 1;
        form.querySelector('[data-step="1"]').disabled = n >= MAX;
        form.dataset.quantity = n;
    }

    // Quick clicks only change the number shown; one request at a time carries the latest number.
    async function sync(form) {
        if (form.dataset.busy) return;
        form.dataset.busy = '1';
        try {
            let move = false;
            for (;;) {
                const want = Number(form.dataset.quantity);
                const data = Object.fromEntries(new FormData(form));
                data.quantity = want;
                if (move) data.move = 'true';
                const answer = await (await post(form.action, data)).json();
                if (answer.needsConfirm) {
                    if (!(await askToMove(answer))) {
                        paint(form, 0);
                        return;
                    }
                    move = true;
                    continue;
                }
                showCart(answer.count, answer.total);
                if (!answer.ok) {
                    paint(form, answer.quantity);
                    toast(answer.message, true);
                    return;
                }
                if (answer.moved) {
                    toast(answer.message);
                    await swapTo(location.href); // the kept items now show their quantities here
                    return;
                }
                if (Number(form.dataset.quantity) === want) return;
                move = false;
            }
        } catch (err) {
            location.reload(); // e.g. the session expired: show the real state
        } finally {
            delete form.dataset.busy;
        }
    }

    /* ---------- "Add to cart" of the home and detail pages ---------- */
    async function add(form, move) {
        const data = Object.fromEntries(new FormData(form));
        if (move) data.move = 'true';
        const answer = await (await post(form.action, data)).json();
        if (answer.needsConfirm) {
            if (await askToMove(answer)) await add(form, true);
            return;
        }
        showCart(answer.count, answer.total);
        toast(answer.message, !answer.ok);
    }

    /* ---------- Replace only the page content ---------- */
    function swap(html) {
        const page = new DOMParser().parseFromString(html, 'text/html');
        const next = page.querySelector('main');
        if (!next) throw new Error('unexpected page');
        document.querySelector('main').replaceWith(next);
        document.title = page.title;
        const badge = page.getElementById('cart-badge');
        if (badge) showCart(Number(badge.textContent) || 0);
        applyTab(currentTab());
    }

    async function swapTo(url) {
        const main = document.querySelector('main');
        main.style.transition = 'opacity 120ms ease-out';
        main.style.opacity = '.55';
        const res = await fetch(url);
        if (!res.ok) throw new Error('page failed');
        swap(await res.text());
    }

    // submitter: the clicked - / + button carries the new quantity
    async function refreshCart(form, submitter) {
        const res = await fetch(form.action, {method: 'POST', body: new URLSearchParams(new FormData(form, submitter))});
        if (!res.ok) throw new Error('update failed');
        swap(await res.text());
    }

    /* ---------- Menu tabs: show / hide, no request ---------- */
    function currentTab() {
        return (new URL(location.href).searchParams.get('tab') || 'ALL').toUpperCase();
    }

    function applyTab(tab) {
        const links = document.querySelectorAll('[data-menu-tab]');
        if (!links.length) return;
        if (![...links].some(a => a.dataset.menuTab === tab)) tab = 'ALL';
        let shown = 0;
        document.querySelectorAll('[data-group]').forEach(card => {
            const on = tab === 'ALL' || card.dataset.group === tab;
            card.classList.toggle('hidden', !on);
            if (on) shown++;
        });
        links.forEach(a => a.toggleAttribute('aria-current', a.dataset.menuTab === tab));
        const count = document.querySelector('[data-menu-count]');
        if (count) count.textContent = shown;
        const empty = document.getElementById('menu-empty');
        if (empty) empty.classList.toggle('hidden', shown > 0);
    }

    document.addEventListener('click', function (e) {
        if (e.defaultPrevented || e.ctrlKey || e.metaKey || e.shiftKey || e.button) return;
        const tab = e.target.closest('a[data-menu-tab]');
        if (tab) {
            e.preventDefault();
            history.replaceState(null, '', tab.href);
            applyTab(tab.dataset.menuTab);
            return;
        }
        const link = e.target.closest('a[data-swap]');
        if (link) {
            e.preventDefault();
            goTo(link.href);
        }
    });

    function goTo(href) {
        const url = new URL(href, location.href);
        if (!url.searchParams.has('tab') && currentTab() !== 'ALL') url.searchParams.set('tab', currentTab());
        history.pushState({swap: true}, '', url);
        swapTo(url.href).catch(() => { location.href = url.href; });
    }

    window.addEventListener('popstate', () => {
        if (document.querySelector('[data-menu-tab]')) swapTo(location.href).catch(() => location.reload());
    });

    document.addEventListener('change', function (e) {
        const form = e.target.closest('form[data-swap-form]');
        if (form) goTo(form.action + '?' + new URLSearchParams(new FormData(form)));
    });

    document.addEventListener('submit', async function (e) {
        const form = e.target;
        if (e.defaultPrevented || form.method === 'dialog') return;
        if (form.matches('[data-swap-form]')) {
            e.preventDefault();
            goTo(form.action + '?' + new URLSearchParams(new FormData(form)));
            return;
        }
        if (form.matches('.qty') && form.dataset.quantity !== undefined) {
            e.preventDefault();
            const step = Number(e.submitter && e.submitter.dataset.step) || 1;
            paint(form, Math.min(MAX, Math.max(0, Number(form.dataset.quantity) + step)));
            sync(form);
            return;
        }
        const path = new URL(form.action, location.href).pathname;
        const action = /\/cart\/add$/.test(path) ? add : (/\/cart\/(update|remove)$/.test(path) ? refreshCart : null);
        if (!action) return;
        e.preventDefault();
        if (form.dataset.busy) return; // a double click must not add twice
        form.dataset.busy = '1';
        try {
            await (action === add ? add(form) : refreshCart(form, e.submitter));
        } catch (err) {
            location.reload();
        } finally {
            delete form.dataset.busy;
        }
    });

    applyTab(currentTab());
})();
