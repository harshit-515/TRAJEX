export const validEmail = value => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value.trim());

const encoder = new TextEncoder();

// Match Java String.isBlank without altering the password supplied to the server.
const blank = /^[\u0009-\u000d\u001c-\u0020\u1680\u2000-\u2006\u2008-\u200a\u2028\u2029\u205f\u3000]*$/u;

export function passwordError(value, isNew = true) {
    if (typeof value !== 'string' || blank.test(value)) return 'Enter your password.';
    if (encoder.encode(value).length > 72) return 'Password must not exceed 72 UTF-8 bytes.';
    if (isNew && Array.from(value).length < 15) return 'Use at least 15 characters.';
    return '';
}

export const validPassword = value => !passwordError(value);
export const validLoginPassword = value => !passwordError(value, false);

export function showFieldError(input, message = '') {
    const error = document.getElementById(`${input.id}-error`);
    if (error)
        error.textContent = message;
    input.setAttribute('aria-invalid', String(Boolean(message)));
}
