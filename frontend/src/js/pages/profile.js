import {
    fetchUserProfile,
    updateUserProfile,
    getTargetRoleName,
    formatProfileDate,
    updateDashboardUsername
} from '../services/profileService.js';

import {
    isLoggedIn,
    logoutAndRedirect
} from '../services/authService.js';

import {
    openRoleSelection
} from './roleSelection.js';

// ==================================================
// 1. Open user profile dialog
// ==================================================

export async function openProfile(showDialog) {

    if (!isLoggedIn()) {
        logoutAndRedirect();
        return;
    }

    showDialog(
        'Your profile',
        `
        <div id="profile-loading"
             class="profile-loading"
             role="status">

            <p>Loading your profile...</p>

        </div>
        `
    );

    const loading = document.getElementById(
        'profile-loading'
    );

    const dialog = document.getElementById(
        'dash-dialog'
    );

    try {

        const user = await fetchUserProfile();

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        renderProfile(user, showDialog);

    } catch (error) {

        if (!isLoggedIn()) {
            logoutAndRedirect();
            return;
        }

        if (!loading?.isConnected || !dialog.open) {
            return;
        }

        showDialog(
            'Your profile',
            `
            <div class="profile-error">

                <p>Unable to load your profile.</p>

                <button
                    type="button"
                    class="dash-action"
                    id="retry-profile">

                    Try again

                </button>

            </div>
            `
        );

        document.getElementById('retry-profile')
            .addEventListener('click', () => {
                openProfile(showDialog);
            });
    }
}

// ==================================================
// 2. Display user profile
// ==================================================

function renderProfile(user, showDialog) {

    showDialog(
        'Your profile',
        `
        <div class="profile-container">

            <div class="profile-header">

                <div
                    class="profile-avatar"
                    id="profile-avatar">
                </div>

                <div class="profile-heading">

                    <h3 id="profile-full-name"></h3>

                    <p id="profile-email"></p>

                </div>

            </div>

            <div class="profile-details">

                <div class="profile-detail-row">

                    <span>Account role</span>

                    <strong id="profile-role"></strong>

                </div>

                <div class="profile-detail-row">

                    <span>Target job role</span>

                    <strong id="profile-target-role"></strong>

                </div>

                <div class="profile-detail-row">

                    <span>Account status</span>

                    <strong id="profile-account-status">
                    </strong>

                </div>

                <div class="profile-detail-row">

                    <span>Member since</span>

                    <strong id="profile-created-at"></strong>

                </div>

            </div>

            <div class="profile-actions">

                <button
                    type="button"
                    class="button button--primary"
                    id="edit-profile-btn">

                    Edit profile

                </button>

                <button
                    type="button"
                    class="profile-secondary-btn"
                    id="change-role-btn">

                    Change target role

                </button>

                <button
                    type="button"
                    class="profile-secondary-btn"
                    id="profile-logout-btn">

                    Logout

                </button>

            </div>

            <div
                id="profile-message"
                class="profile-message"
                role="status"
                hidden>
            </div>

        </div>
        `
    );

    // Display real backend data safely

    document.getElementById(
        'profile-full-name'
    ).textContent = user.fullName || 'Student';

    document.getElementById(
        'profile-email'
    ).textContent = user.email || 'Not available';

    document.getElementById(
        'profile-role'
    ).textContent = user.role || 'USER';

    document.getElementById(
        'profile-target-role'
    ).textContent = getTargetRoleName(user);

    document.getElementById(
        'profile-created-at'
    ).textContent = formatProfileDate(
        user.createdAt
    );

    // Account status

    const accountStatus = document.getElementById(
        'profile-account-status'
    );

    accountStatus.textContent =
        user.active ? 'Active' : 'Inactive';

    accountStatus.className =
        user.active
            ? 'profile-active'
            : 'profile-inactive';

    // Generate initials for profile avatar

    document.getElementById(
        'profile-avatar'
    ).textContent = generateInitials(
        user.fullName
    );

    // Edit profile button

    document.getElementById(
        'edit-profile-btn'
    ).addEventListener('click', () => {

        renderEditProfile(user, showDialog);
    });

    // Target job role selection button

    const changeRoleButton = document.getElementById(
        'change-role-btn'
    );

    changeRoleButton.textContent = user.targetJobRole
        ? 'Change target role'
        : 'Select target role';

    changeRoleButton.addEventListener('click', () => {

        if (!isLoggedIn()) {
            logoutAndRedirect();
            return;
        }

        openRoleSelection(
            showDialog,
            openProfile
        );
    });

    // Logout button

    document.getElementById(
        'profile-logout-btn'
    ).addEventListener(
        'click',
        logoutAndRedirect
    );
}

// ==================================================
// 3. Display edit profile form
// ==================================================

function renderEditProfile(user, showDialog) {

    showDialog(
        'Edit profile',
        `
        <form
            id="edit-profile-form"
            class="profile-edit-form"
            novalidate>

            <div class="profile-form-field">

                <label for="edit-full-name">
                    Full name
                </label>

                <input
                    type="text"
                    id="edit-full-name"
                    placeholder="Enter your full name"
                    autocomplete="name"
                    minlength="2"
                    maxlength="100"
                    aria-describedby="edit-name-error"
                    required>

                <span
                    id="edit-name-error"
                    class="profile-field-error"
                    aria-live="polite">
                </span>

            </div>

            <div class="profile-form-field">

                <label for="edit-email">
                    Email address
                </label>

                <input
                    type="email"
                    id="edit-email"
                    readonly>

            </div>

            <div class="profile-form-field">

                <label for="edit-target-role">
                    Target job role
                </label>

                <input
                    type="text"
                    id="edit-target-role"
                    readonly>

            </div>

            <div class="profile-actions">

                <button
                    type="submit"
                    class="button button--primary"
                    id="save-profile-btn">

                    Save changes

                </button>

                <button
                    type="button"
                    class="profile-secondary-btn"
                    id="cancel-profile-btn">

                    Cancel

                </button>

            </div>

            <div
                id="edit-profile-message"
                class="profile-message"
                role="status"
                hidden>
            </div>

        </form>
        `
    );

    const form = document.getElementById(
        'edit-profile-form'
    );

    const fullName = document.getElementById(
        'edit-full-name'
    );

    const email = document.getElementById(
        'edit-email'
    );

    const targetRole = document.getElementById(
        'edit-target-role'
    );

    const saveButton = document.getElementById(
        'save-profile-btn'
    );

    const cancelButton = document.getElementById(
        'cancel-profile-btn'
    );

    const nameError = document.getElementById(
        'edit-name-error'
    );

    const message = document.getElementById(
        'edit-profile-message'
    );

    let busy = false;

    // Populate current user information

    fullName.value = user.fullName || '';

    email.value = user.email || '';

    targetRole.value = getTargetRoleName(user);

    fullName.focus();

    // Clear errors while typing

    fullName.addEventListener('input', () => {

        nameError.textContent = '';

        fullName.removeAttribute('aria-invalid');

        message.hidden = true;
    });

    // Cancel editing

    cancelButton.addEventListener('click', () => {

        if (busy) {
            return;
        }

        renderProfile(user, showDialog);
    });

    // Save profile changes

    form.addEventListener('submit', async event => {

        event.preventDefault();

        if (busy) {
            return;
        }

        const updatedName = fullName.value.trim();

        // Validate full name

        if (
            updatedName.length < 2 ||
            updatedName.length > 100
        ) {

            nameError.textContent =
                'Full name must contain 2–100 characters.';

            fullName.setAttribute(
                'aria-invalid',
                'true'
            );

            fullName.focus();

            return;
        }

        // Prevent unnecessary API request

        if (updatedName === user.fullName) {

            renderProfile(user, showDialog);

            return;
        }

        busy = true;

        saveButton.disabled = true;

        cancelButton.disabled = true;

        fullName.disabled = true;

        saveButton.textContent = 'Saving...';

        form.setAttribute('aria-busy', 'true');

        message.hidden = true;

        try {

            const updatedUser =
                await updateUserProfile(
                    updatedName
                );

            // Update dashboard username immediately

            updateDashboardUsername(
                updatedUser.fullName
            );

            const dialog = document.getElementById(
                'dash-dialog'
            );

            if (!form.isConnected || !dialog.open) {
                return;
            }

            // Display updated profile

            renderProfile(
                updatedUser,
                showDialog
            );

            const successMessage =
                document.getElementById(
                    'profile-message'
                );

            successMessage.textContent =
                'Profile updated successfully!';

            successMessage.className =
                'profile-message profile-success';

            successMessage.hidden = false;

        } catch (error) {

            if (!isLoggedIn()) {

                logoutAndRedirect();

                return;
            }

            let errorMessage =
                'Unable to update your profile.';

            if (error.status === 400) {

                errorMessage =
                    'Please enter a valid full name.';

            } else if (error.status === 403) {

                errorMessage =
                    'You do not have permission to update this profile.';

            } else if (error.status >= 500) {

                errorMessage =
                    'Server error. Please try again later.';

            } else if (!error.status) {

                errorMessage =
                    'Check your connection and try again.';
            }

            message.textContent = errorMessage;

            message.className =
                'profile-message profile-error';

            message.hidden = false;

        } finally {

            busy = false;

            saveButton.disabled = false;

            cancelButton.disabled = false;

            fullName.disabled = false;

            saveButton.textContent = 'Save changes';

            form.removeAttribute('aria-busy');
        }
    });
}

// ==================================================
// 4. Generate profile initials
// ==================================================

function generateInitials(fullName) {

    if (!fullName || !fullName.trim()) {
        return 'U';
    }

    const words = fullName.trim().split(/\s+/);

    if (words.length === 1) {

        return words[0]
            .charAt(0)
            .toUpperCase();
    }

    return (
        words[0].charAt(0) +
        words[words.length - 1].charAt(0)
    ).toUpperCase();
}