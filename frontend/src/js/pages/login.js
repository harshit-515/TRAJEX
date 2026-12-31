import { createRetryTimer } from '../utils/retryTimer.js';
import {
    validEmail,
    passwordError,
    showFieldError
} from '../utils/validation.js';

import {
    validateNewPassword
} from './register.js';

import {
    register,
    login,
    isLoggedIn, getProfile
} from '../services/authService.js';

// ==================================================
// Initialize authentication forms
// ==================================================

export async function initAuth() {

    const form = document.querySelector('.auth-form');

    if (!form) {
        return;
    }

    const mode = form.dataset.mode;
    if (mode !== 'login' && mode !== 'register') return;

    const submit = form.querySelector('[type=submit]');

    const status = document.querySelector('.auth-status');

    const returnToAssessment =
        new URLSearchParams(location.search)
            .get('next') === 'assessment';

    const landing = '../../index.html';

    const continueUrl = returnToAssessment
        ? `${landing}?assessment=start`
        : landing;

    const loginDestination = returnToAssessment
        ? continueUrl
        : 'dashboard.html';

    // ==================================================
    // Redirect already authenticated users
    // ==================================================

    if (isLoggedIn()) {
        submit.disabled = true;
        try {
            const profile = await getProfile();
            if (profile && isLoggedIn()) {
                window.location.replace(loginDestination);
                return;
            }
        } catch {
            // An expired session is removed by apiRequest. Allow login on network failure.
        }
    }

    // ==================================================
    // Navigation links
    // ==================================================

    document.querySelectorAll('[data-return]')
        .forEach(link => {

            const base = link.getAttribute('href');

            if (returnToAssessment) {

                link.setAttribute(
                    'href',
                    `${base}?next=assessment`
                );
            }
        });

    document.querySelectorAll('[data-continue]')
        .forEach(link => {

            link.href = continueUrl;
        });

    // ==================================================
    // Form fields
    // ==================================================

    const fields = [
        ...form.querySelectorAll('input')
    ];

    const email = document.getElementById('email');

    const password = document.getElementById('password');

    const confirmation =
        document.getElementById('confirmation');

    const name = document.getElementById('full-name');

    const sample = document.querySelector('.auth-sample');

    const original = submit.textContent;

    let busy = false;
    const retry = createRetryTimer(submit, status);

    // ==================================================
    // Remove login and registration demo elements
    // ==================================================

    if (mode === 'login' || mode === 'register') {

        const previewNote =
            document.querySelector('.auth-preview-note');

        if (previewNote) {
            previewNote.remove();
        }

        if (sample) {
            sample.remove();
        }
    }

    // ==================================================
    // Clear previous messages
    // ==================================================

    function clearStatus() {

        status.hidden = true;

        status.replaceChildren();

        status.removeAttribute('data-state');
    }

    // ==================================================
    // Display error message
    // ==================================================

    function showError(message) {

        status.replaceChildren();

        status.textContent = message;

        status.setAttribute('data-state', 'error');

        status.hidden = false;

        status.focus();
    }

    // ==================================================
    // Display success message
    // ==================================================

    function result(message, href, label) {

        status.replaceChildren(
            document.createTextNode(message)
        );

        const a = document.createElement('a');

        a.className = 'auth-result-link';

        a.href = href;

        a.textContent = label;

        status.append(a);

        status.setAttribute('data-state', 'success');

        status.hidden = false;

        status.focus();
    }

    // ==================================================
    // Form validation
    // ==================================================

    function validate() {

        let first = null;

        const check = (field, message) => {

            if (!field) {
                return;
            }

            showFieldError(field, message);

            if (message && !first) {
                first = field;
            }
        };

        // Validate full name

        check(
            name,
            name && name.value.trim().length < 2
                ? 'Enter at least two characters.'
                : ''
        );

        // Validate email

        check(
            email,
            email && !validEmail(email.value)
                ? 'Enter a valid email address.'
                : ''
        );

        // Validate login password

        if (mode === 'login') {
            check(password, passwordError(password.value, false));
        }

        // Validate registration and reset passwords

        if (mode === 'register') {

            const errors = validateNewPassword(
                password.value,
                confirmation.value
            );

            check(password, errors.password);

            check(
                confirmation,
                errors.confirmation
            );
        }

        if (first) {
            first.focus();
        }

        return !first;
    }

    // ==================================================
    // Clear validation errors while typing
    // ==================================================

    fields.forEach(field => {

        field.addEventListener('input', () => {

            showFieldError(field);

            if (!retry.active()) clearStatus();
        });
    });

    // ==================================================
    // Password visibility toggle
    // ==================================================

    document.querySelectorAll('.password-toggle')
        .forEach(button => {

            button.addEventListener('click', () => {

                const input = document.getElementById(
                    button.dataset.target
                );

                if (!input) {
                    return;
                }

                const visible =
                    input.type === 'password';

                input.type = visible
                    ? 'text'
                    : 'password';

                button.setAttribute(
                    'aria-label',
                    visible
                        ? 'Hide password'
                        : 'Show password'
                );

                button.setAttribute(
                    'aria-pressed',
                    String(visible)
                );

                const eyeSlash =
                    button.querySelector('.eye-slash');

                if (eyeSlash) {

                    eyeSlash.style.display = visible
                        ? ''
                        : 'none';
                }
            });
        });

    // ==================================================
    // Start loading animation
    // ==================================================

    function startLoading() {

        busy = true;

        submit.disabled = true;

        fields.forEach(field => {

            field.disabled = true;
        });

        if (sample) {
            sample.disabled = true;
        }

        form.setAttribute('aria-busy', 'true');

        submit.replaceChildren();

        const spinner = document.createElement('span');

        spinner.className = 'auth-spinner';

        spinner.setAttribute('aria-hidden', 'true');

        let loadingText = ' Checking…';

        if (mode === 'register') {

            loadingText = ' Creating account…';

        } else if (mode === 'login') {

            loadingText = ' Logging in…';
        }

        submit.append(
            spinner,
            document.createTextNode(loadingText)
        );
    }

    // ==================================================
    // Stop loading animation
    // ==================================================

    function stopLoading() {

        fields.forEach(field => {

            field.disabled = false;
        });

        if (!retry.active()) {
            submit.textContent = original;
            submit.disabled = false;
        }

        if (sample) {
            sample.disabled = false;
        }

        form.removeAttribute('aria-busy');

        busy = false;
    }

    // ==================================================
    // Reset authentication form
    // ==================================================

    function resetAuthForm() {

        form.reset();

        fields.forEach(field => {

            field.value = '';

            showFieldError(field);

            if (
                field.id === 'password' ||
                field.id === 'confirmation'
            ) {

                field.type = 'password';
            }
        });

        document.querySelectorAll('.password-toggle')
            .forEach(button => {

                button.setAttribute(
                    'aria-pressed',
                    'false'
                );

                button.setAttribute(
                    'aria-label',
                    'Show password'
                );

                const eyeSlash =
                    button.querySelector('.eye-slash');

                if (eyeSlash) {
                    eyeSlash.style.display = 'none';
                }
            });
    }

    // ==================================================
    // Backend registration
    // POST /api/auth/register
    // ==================================================

    async function handleRegistration() {

        try {

            await register(
                name.value.trim(),
                email.value.trim(),
                password.value
            );

            resetAuthForm();

            const suffix = returnToAssessment
                ? '?next=assessment'
                : '';

            result(
                'Account created successfully! ',
                `login.html${suffix}`,
                'Continue to login →'
            );

        } catch (error) {

            if (error.status === 409) {

                showFieldError(
                    email,
                    'This email is already registered.'
                );

                showError(
                    'An account already exists with this email.'
                );

                return;
            }

            if (error.status === 400) {

                showError(
                    'Please check your registration details.'
                );

                return;
            }

            handleRequestError(error);
        }
    }

    // ==================================================
    // Backend login
    // POST /api/auth/login
    // ==================================================

    async function handleLogin() {

        try {

            await login(
                email.value.trim(),
                password.value
            );

            // Verify authenticated session

            if (!isLoggedIn()) {

                showError(
                    'Unable to establish a login session.'
                );

                return;
            }

            resetAuthForm();

            // Redirect to dashboard or assessment

            window.location.replace(
                loginDestination
            );

        } catch (error) {

            if (
                error.status === 401 ||
                error.status === 403
            ) {

                showError(
                    'Invalid email or password.'
                );

                password.value = '';

                return;
            }

            if (error.status === 400) {

                showError(
                    'Please enter valid login details.'
                );

                return;
            }

            handleRequestError(error);
        }
    }

    // ==================================================
    // Common request error handling
    // ==================================================

    function handleRequestError(error) {

        if (error.status === 429) {

            retry.start(error.retryAfterSeconds, showError);

            return;
        }

        if (error.status >= 500) {

            showError(
                'Server error. Please try again later.'
            );

            return;
        }

        if (
            error.name === 'TimeoutError' ||
            error.name === 'AbortError'
        ) {

            showError(
                'Request timed out. Please try again.'
            );

            return;
        }

        if (!error.status) {

            showError(
                'Unable to complete the request. Check your connection and backend.'
            );

            return;
        }

        showError(
            'Something went wrong. Please try again.'
        );
    }

    // ==================================================
    // Form submission
    // ==================================================

    form.addEventListener('submit', async event => {

        event.preventDefault();

        if (busy || retry.active()) {
            return;
        }

        clearStatus();

        if (!validate()) {
            return;
        }

        startLoading();

        try {

            if (mode === 'register') {

                await handleRegistration();

            } else {
                await handleLogin();
            }

        } catch {

            showError(
                'Something went wrong. Please try again.'
            );

        } finally {

            stopLoading();
        }
    });

    submit.disabled = false;
}

// ==================================================
// Initialize authentication
// ==================================================

if (document.readyState === 'loading') {

    document.addEventListener(
        'DOMContentLoaded',
        initAuth,
        { once: true }
    );

} else {

    initAuth();
}
