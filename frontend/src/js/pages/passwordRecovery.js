import { createRetryTimer } from '../utils/retryTimer.js';
import {
    forgotPassword,
    resetPassword,
    logout
} from '../services/authService.js';

import {
    validEmail,
    showFieldError
} from '../utils/validation.js';

import {
    validateNewPassword
} from './register.js';

// ==================================================
// Initialize password recovery
// ==================================================

export function initPasswordRecovery() {

    const form = document.querySelector('.auth-form');

    if (!form) {
        return;
    }

    const mode = form.dataset.mode;
    if (mode !== 'forgot' && mode !== 'reset') return;

    const submit = form.querySelector('[type=submit]');

    const status = document.querySelector('.auth-status');

    const email = document.getElementById('email');

    const token = document.getElementById('reset-token');

    const password = document.getElementById('password');

    const confirmation =
        document.getElementById('confirmation');

    const fields = [
        ...form.querySelectorAll('input')
    ];

    const original = submit.textContent;

    const params = new URLSearchParams(
        window.location.search
    );

    const suffix = params.get('next') === 'assessment'
        ? '?next=assessment'
        : '';

    let busy = false;

    let completed = false;
    const retry = createRetryTimer(submit, status);

    // ==================================================
    // Read reset token from URL if available
    // ==================================================

    if (mode === 'reset' && token) {

        const urlToken = params.get('token');

        if (urlToken) {

            token.value = urlToken.trim();

            // Remove token from browser address bar

            const cleanUrl = new URL(
                window.location.href
            );

            cleanUrl.searchParams.delete('token');

            window.history.replaceState(
                null,
                '',
                cleanUrl.pathname +
                cleanUrl.search +
                cleanUrl.hash
            );
        }
    }

    // ==================================================
    // Preserve navigation
    // ==================================================

    document.querySelectorAll('[data-return]')
        .forEach(link => {

            const base = link.getAttribute('href');

            if (base && suffix) {

                link.href = base + suffix;
            }
        });

    document.querySelectorAll('[data-continue]')
        .forEach(link => {

            link.href = '../../index.html';
        });

    // ==================================================
    // Clear status messages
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

        status.setAttribute(
            'data-state',
            'error'
        );

        status.hidden = false;

        status.focus();
    }

    // ==================================================
    // Display successful response
    // ==================================================

    function showSuccess(message, href, label) {

        status.replaceChildren(
            document.createTextNode(message)
        );

        const link = document.createElement('a');

        link.className = 'auth-result-link';

        link.href = href;

        link.textContent = label;

        status.append(link);

        status.setAttribute(
            'data-state',
            'success'
        );

        status.hidden = false;

        status.focus();
    }

    // ==================================================
    // Forgot password validation
    // ==================================================

    function validateForgotPassword() {

        if (!email || !validEmail(email.value)) {

            if (email) {

                showFieldError(
                    email,
                    'Enter a valid email address.'
                );

                email.focus();
            }

            return false;
        }

        return true;
    }

    // ==================================================
    // Reset password validation
    // ==================================================

    function validateResetPassword() {

        let firstError = null;

        function check(field, message) {

            showFieldError(field, message);

            if (message && !firstError) {

                firstError = field;
            }
        }

        if (!token || !password || !confirmation) {

            showError(
                'Password reset form is incomplete.'
            );

            return false;
        }

        // Validate reset token

        const tokenValue = token.value.trim();

        if (!tokenValue) {

            check(
                token,
                'Enter the reset token received by email.'
            );

        } else if (!/^[A-Za-z0-9_-]{43}$/.test(tokenValue)) {

            check(
                token,
                'Invalid reset token.'
            );

        } else {

            check(token, '');
        }

        // Validate new password

        const errors = validateNewPassword(
            password.value,
            confirmation.value
        );

        check(password, errors.password);

        check(
            confirmation,
            errors.confirmation
        );

        if (firstError) {

            firstError.focus();

            return false;
        }

        return true;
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

        form.setAttribute('aria-busy', 'true');

        submit.replaceChildren();

        const spinner = document.createElement('span');

        spinner.className = 'auth-spinner';

        spinner.setAttribute('aria-hidden', 'true');

        const loadingText = mode === 'forgot'
            ? ' Sending request…'
            : ' Resetting password…';

        submit.append(
            spinner,
            document.createTextNode(loadingText)
        );
    }

    // ==================================================
    // Stop loading animation
    // ==================================================

    function stopLoading() {

        busy = false;

        form.removeAttribute('aria-busy');

        if (completed) {

            submit.disabled = true;

            submit.textContent = 'Password reset';

            return;
        }

        fields.forEach(field => {

            field.disabled = false;
        });

        if (!retry.active()) {
            submit.disabled = false;
            submit.textContent = original;
        }
    }

    // ==================================================
    // Forgot password API
    // POST /api/auth/forgot-password
    // ==================================================

    async function handleForgotPassword() {

        try {

            await forgotPassword(
                email.value.trim()
            );

            showSuccess(
                'If an account exists for this email, '
                    + 'a password reset token will be sent. ',
                'reset-password.html' + suffix,
                'Reset password →'
            );

        } catch (error) {

            if (error.status === 400) {

                showError(
                    'Please enter a valid email address.'
                );

                return;
            }

            handleRequestError(error);
        }
    }

    // ==================================================
    // Reset password API
    // POST /api/auth/reset-password
    // ==================================================

    async function handleResetPassword() {

        try {

            await resetPassword(
                token.value.trim(),
                password.value
            );

            // Clear existing local login session

            logout();

            // Clear sensitive fields

            token.value = '';

            password.value = '';

            confirmation.value = '';

            password.type = 'password';

            confirmation.type = 'password';

            completed = true;

            showSuccess(
                'Your password has been reset successfully! ',
                'login.html' + suffix,
                'Continue to login →'
            );

        } catch (error) {

            if (
                error.status === 400 ||
                error.status === 404 ||
                error.status === 410
            ) {

                showError(
                    'Invalid, expired or already used reset token. '
                        + 'Please check your details or request a new token.'
                );

                return;
            }

            handleRequestError(error);
        }
    }

    // ==================================================
    // Common error handling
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
                'Unable to complete the request. '
                    + 'Check your connection and backend.'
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

        if (busy || completed || retry.active()) {
            return;
        }

        clearStatus();

        if (
            mode === 'forgot' &&
            !validateForgotPassword()
        ) {

            return;
        }

        if (
            mode === 'reset' &&
            !validateResetPassword()
        ) {

            return;
        }

        startLoading();

        try {

            if (mode === 'forgot') {

                await handleForgotPassword();

            } else if (mode === 'reset') {

                await handleResetPassword();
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
// Initialize after DOM is ready
// ==================================================

if (document.readyState === 'loading') {

    document.addEventListener(
        'DOMContentLoaded',
        initPasswordRecovery,
        { once: true }
    );

} else {

    initPasswordRecovery();
}
