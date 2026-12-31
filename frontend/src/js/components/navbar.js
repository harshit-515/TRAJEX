// Shared site navigation. Position, not wheel direction, controls the two states.

export function initNavbar() {
    const header = document.querySelector('[data-site-header]');
    const rail = document.querySelector('[data-site-rail]');
    if (!header || !rail || header.dataset.navReady)
        return;
    header.dataset.navReady = 'true';
    let compact = false;
    let queued = false;
    rail.inert = true;
    rail.setAttribute('aria-hidden', 'true');
    const sections = document.body.classList.contains('landing-page') ? [['journey', 'story'], ['experience', 'outcomes'], ['faq', 'faq']].map(([key, id]) => [key, document.getElementById(id)]) : [];
    let currentKey;

    function syncSection() {
        if (!sections.length)
            return;
        let key = 'home';
        for (const [name, el] of sections) {
            if (el && el.getBoundingClientRect().top <= window.innerHeight * .30)
                key = name;
        }
        if (key === currentKey)
            return;
        currentKey = key;
        for (const el of [...header.querySelectorAll('[data-nav-key]'), ...rail.querySelectorAll('[data-nav-key]')]) {
            if (el.getAttribute('aria-current') === 'location')
                el.removeAttribute('aria-current');
            if (el.dataset.navKey === key)
                el.setAttribute('aria-current', 'location');
        }
    }

    function sync() {
        queued = false;
        const y = Math.max(0, window.scrollY);
        const next = compact ? y > 4 : y > 12;
        syncSection();
        if (next === compact)
            return;
        const old = compact ? rail : header;
        const fresh = next ? rail : header;
        const active = document.activeElement;
        const key = old.contains(active) ? active.dataset.navKey : null;
        compact = next;
        fresh.inert = false;
        fresh.removeAttribute('aria-hidden');
        document.body.classList.toggle('nav-compact', compact);
        if (key) {
            const target = [...fresh.querySelectorAll('[data-nav-key]')].find(el => el.dataset.navKey === key);
            (target || fresh.querySelector('[data-nav-key]'))?.focus({ preventScroll: true });
        }
        old.inert = true;
        old.setAttribute('aria-hidden', 'true');
    }

    function queue() {
        if (!queued) {
            queued = true;
            requestAnimationFrame(sync);
        }
    }
    window.addEventListener('scroll', queue, { passive: true });
    window.addEventListener('pageshow', queue);
    window.addEventListener('resize', queue, { passive: true });
    rail.addEventListener('click', e => {
        const proxy = e.target.closest('[data-nav-proxy]');
        if (proxy)
            document.getElementById(proxy.dataset.navProxy)?.click();
    });
    document.body.classList.add('nav-ready');
    sync();
}
if (document.readyState === 'loading')
    document.addEventListener('DOMContentLoaded', initNavbar, { once: true });
else
    initNavbar();
