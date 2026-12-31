import { initNavbar } from './components/navbar.js';

import { initLanding } from './pages/landing.js';

import { initAssessment } from './pages/assessment.js';

import { initPreview } from './pages/landingPreview.js';

import {
    isLoggedIn
} from './services/authService.js';

// ==================================================
// TRAJEX - Main Application Entry Point
// ==================================================

// ==================================================
// 1. Detect assessment navigation source
// ==================================================

const dashboard = new URL(
    '/src/pages/dashboard.html',
    location.origin
);

const previous = document.referrer
    ? new URL(document.referrer)
    : null;

const fromDashboard =
    previous?.origin === dashboard.origin &&
    previous.pathname === dashboard.pathname &&
    new URLSearchParams(
        location.search
    ).get('assessment') === 'start';

const dialog = document.getElementById(
    'assessment-dialog'
);

// ==================================================
// 2. Authentication-aware navigation
// ==================================================

const links = document.querySelectorAll(
    'a.nav-login, a[data-nav-key="login"]'
);

let lastState;

function syncAccount() {

    const signedIn = isLoggedIn();

    if (signedIn === lastState) {
        return;
    }

    lastState = signedIn;

    const label = signedIn
        ? 'My profile'
        : 'Log in';

    for (const link of links) {

        link.href = signedIn
            ? '/src/pages/dashboard.html?view=profile'
            : '/src/pages/login.html';

        link.title = label;

        link.setAttribute(
            'aria-label',
            label
        );

        // Hide guest login icon on compact sidebar

        if (link.classList.contains('rail-link')) {

            link.style.display = signedIn
                ? 'none'
                : '';

        } else {

            link.textContent = label;
        }
    }
}

// ==================================================
// 3. Synchronize authentication state
// ==================================================

syncAccount();

window.addEventListener(
    'pageshow',
    syncAccount
);

window.addEventListener(
    'focus',
    syncAccount
);

setInterval(syncAccount, 1000);

// ==================================================
// 4. Return to dashboard after closing assessment
// ==================================================

dialog?.addEventListener('close', () => {

    syncAccount();

    if (fromDashboard && isLoggedIn()) {

        location.replace(dashboard.href);
    }

}, { once: true });

// ==================================================
// 5. Initialize application modules
// ==================================================

initNavbar();

initLanding();

initAssessment();

initPreview();