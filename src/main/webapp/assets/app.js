// Small helpers. Every page also works without this file.
const all = (selector, root = document) => [...root.querySelectorAll(selector)];

// Light and dark theme
all('[data-theme-toggle]').forEach(button => button.addEventListener('click', () => {
    const next = document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark';
    document.documentElement.dataset.theme = next;
    try { localStorage.setItem('theme', next); } catch { /* private window */ }
}));

// Menu on small screens
const sidebar = document.getElementById('sidebar');
const setMenu = open => {
    document.body.classList.toggle('menu-open', open);
    all('[data-menu]').forEach(b => b.setAttribute('aria-expanded', open));
    if (open) sidebar.querySelector('a')?.focus();
};
all('[data-menu]').forEach(b => b.addEventListener('click', () => setMenu(!document.body.classList.contains('menu-open'))));
document.querySelector('.scrim')?.addEventListener('click', () => setMenu(false));
document.addEventListener('keydown', event => {
    if (event.key === 'Escape') setMenu(false);
    // "/" jumps to the search box
    if (event.key === '/' && !/INPUT|TEXTAREA|SELECT/.test(document.activeElement.tagName)) {
        const search = document.querySelector('input[type=search]');
        if (search) { event.preventDefault(); search.focus(); }
    }
});

// Messages can be dismissed
all('.flash button').forEach(b => b.addEventListener('click', () => b.closest('.flash').remove()));

// Filters apply as soon as a choice changes
all('form[data-auto] select, form[data-auto] input[type=checkbox]').forEach(input =>
    input.addEventListener('change', () => input.form.requestSubmit()));

// Ask before steps that can't be undone: <button data-confirm="Question?">
const dialog = document.getElementById('confirm');
let confirmed = null;
document.addEventListener('submit', event => {
    const question = event.submitter?.dataset.confirm;
    if (question && confirmed !== event.submitter && dialog?.showModal) {
        event.preventDefault();
        dialog.querySelector('p').textContent = question;
        dialog.querySelector('[value=yes]').textContent = event.submitter.textContent.trim();
        dialog.returnValue = '';
        dialog.onclose = () => {
            if (dialog.returnValue === 'yes') {
                confirmed = event.submitter;
                event.target.requestSubmit(event.submitter);
            }
        };
        dialog.showModal();
        return;
    }
    // A double click must not send the form twice
    if (event.target.method === 'post') {
        setTimeout(() => all('button', event.target).forEach(b => { b.disabled = true; }));
    }
});
// The browser's Back button can show a page whose buttons were disabled
window.addEventListener('pageshow', event => {
    if (event.persisted) all('form button').forEach(b => { b.disabled = false; });
});

// 95 -> "1h 35m", shown next to a minutes field
const duration = minutes => {
    const h = Math.floor(minutes / 60);
    const m = minutes % 60;
    return [h ? h + 'h' : '', m || !h ? m + 'm' : ''].join(' ').trim();
};
all('input[data-minutes]').forEach(input => {
    const hint = document.createElement('output');
    hint.className = 'as-hours';
    input.after(hint);
    const show = () => { hint.textContent = input.value > 0 ? '= ' + duration(Number(input.value)) : ''; };
    input.addEventListener('input', show);
    show();
});
all('[data-set-minutes]').forEach(b => b.addEventListener('click', () => {
    const input = document.getElementById('minutes');
    input.value = b.dataset.setMinutes;
    input.dispatchEvent(new Event('input'));
}));

// Remaining characters for long texts
all('textarea[maxlength]').forEach(area => {
    const counter = document.createElement('small');
    counter.className = 'counter';
    area.after(counter);
    const show = () => { counter.textContent = area.value.length + ' / ' + area.maxLength; };
    area.addEventListener('input', show);
    show();
});

// "Select all" on the review page
const master = document.querySelector('[data-select-all]');
if (master) {
    const boxes = all('input[name=ids]');
    const count = document.querySelector('[data-selected]');
    const show = () => {
        const selected = boxes.filter(b => b.checked).length;
        master.checked = selected > 0 && selected === boxes.length;
        master.indeterminate = selected > 0 && selected < boxes.length;
        count.textContent = selected + ' selected';
    };
    master.addEventListener('change', () => { boxes.forEach(b => { b.checked = master.checked; }); show(); });
    boxes.forEach(b => b.addEventListener('change', show));
    show();
}

// User form: show only the fields that belong to the chosen role
const role = document.querySelector('select[data-role]');
if (role) {
    const show = () => all('[data-for-role]').forEach(part => { part.hidden = part.dataset.forRole !== role.value; });
    role.addEventListener('change', show);
    show();
}

// Demo logins on the local login page
all('[data-demo]').forEach(b => b.addEventListener('click', () => {
    document.getElementById('email').value = b.dataset.demo;
    document.getElementById('password').value = 'Demo@123';
    document.querySelector('.login-form form').requestSubmit();
}));

all('[data-print]').forEach(b => b.addEventListener('click', () => window.print()));
