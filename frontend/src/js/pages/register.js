import { passwordError } from '../utils/validation.js';

export function validateNewPassword(password, confirmation) {
    return {
        password: passwordError(password),
        confirmation: confirmation && confirmation === password
            ? '' : 'Enter the same password again.'
    };
}
