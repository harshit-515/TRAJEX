import {
    isLoggedIn,
    getProfile,
    logoutAndRedirect
} from './authService.js';

// ==================================================
// Verify dashboard authentication
// ==================================================

async function initializeDashboardAuth() {

    if (!isLoggedIn()) {

        logoutAndRedirect();

        return;
    }

    try {

        // Verify JWT with backend

        const user = await getProfile();

        if (!user) {

            logoutAndRedirect();

            return;
        }

        // Display authenticated user name

        const userName = document.getElementById(
            'authenticated-user-name'
        );

        if (userName) {

            userName.textContent =
                user.fullName || 'Student';
        }

        // Display dashboard after authentication

        document.body.hidden = false;

        document.documentElement.style.visibility =
            'visible';

        // Load existing dashboard functionality

        await import('../pages/dashboard.js');

    } catch (error) {

        if (
            !isLoggedIn()
        ) {

            logoutAndRedirect();

            return;
        }

        document.body.hidden = false;

        document.documentElement.style.visibility =
            'visible';

        const message = document.createElement('p');

        message.textContent = error.status === 403
            ? 'Your account does not have permission to view this dashboard.'
            : 'Unable to load dashboard. Please check your connection and refresh.';

        message.style.padding = '30px';

        message.style.textAlign = 'center';

        const retry = document.createElement('button');

        retry.textContent = 'Retry';

        retry.className = 'button button--primary';

        retry.addEventListener('click', () => {

            window.location.reload();
        });

        const logoutButton =
            document.createElement('button');

        logoutButton.textContent = 'Logout';

        logoutButton.className =
            'button button--primary';

        logoutButton.addEventListener(
            'click',
            logoutAndRedirect
        );

        document.body.replaceChildren(
            message,
            retry,
            logoutButton
        );
    }
}

// ==================================================
// Logout button
// ==================================================

function initializeLogout() {

    const logoutButton =
        document.getElementById('logout-btn');

    if (!logoutButton) {
        return;
    }

    logoutButton.addEventListener('click', () => {

        logoutAndRedirect();
    });
}

// ==================================================
// Monitor JWT expiration
// ==================================================

function monitorSession() {

    window.setInterval(() => {

        if (!isLoggedIn()) {

            logoutAndRedirect();
        }

    }, 10000);
}

// ==================================================
// Handle browser back navigation
// ==================================================

window.addEventListener('pageshow', event => {

    if (event.persisted) {

        if (!isLoggedIn()) {

            logoutAndRedirect();

            return;
        }

        window.location.reload();
    }
});

// ==================================================
// Initialize dashboard authentication
// ==================================================

initializeLogout();

monitorSession();

initializeDashboardAuth();
