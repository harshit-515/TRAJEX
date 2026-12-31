import {
    fetchJobRoles,
    fetchRoleSkills,
    updateTargetRole
} from '../services/roleService.js';

import {
    fetchUserProfile
} from '../services/profileService.js';

export async function openRoleSelection(showDialog, openProfile) {

    showDialog('Target job role', `
        <div class="profile-loading" id="role-loading">
            Loading job roles...
        </div>
    `);

    const loading = document.getElementById('role-loading');
    const dialog = document.getElementById('dash-dialog');

    try {
        const [roles, user] = await Promise.all([
            fetchJobRoles(),
            fetchUserProfile()
        ]);

        if (!loading.isConnected || !dialog.open) {
            return;
        }

        if (!Array.isArray(roles) || roles.length === 0) {
            throw new Error('No job roles are currently available.');
        }

        renderRoleSelection(
            roles,
            user,
            showDialog,
            openProfile
        );

    } catch (error) {
        if (!loading.isConnected || !dialog.open) {
            return;
        }

        loading.className = 'profile-message profile-error';
        loading.textContent =
            error.message || 'Unable to load job roles.';
    }
}

function renderRoleSelection(roles, user, showDialog, openProfile) {

    showDialog('Choose your target role', `
        <div class="profile-container" id="role-container">

            <p class="role-description">
                Select the career you want to prepare for.
            </p>

            <div class="profile-form-field">
                <label for="target-role-select">
                    Target job role
                </label>

                <select id="target-role-select">
                    <option value="">Select a job role</option>
                </select>
            </div>

            <p id="role-description" class="role-description"></p>

            <div id="role-skills-section" hidden>
                <h3 class="role-skills-heading">
                    Required skills
                </h3>

                <div id="role-skills-list"
                     class="role-skills-list">
                </div>
            </div>

            <div id="role-message"
                 class="profile-message"
                 role="status"
                 hidden>
            </div>

            <div class="profile-actions">

                <button type="button"
                        class="button button--primary"
                        id="save-role-btn"
                        disabled>
                    Save role
                </button>

                <button type="button"
                        class="profile-secondary-btn"
                        id="back-profile-btn">
                    Back to profile
                </button>

            </div>

        </div>
    `);

    const container = document.getElementById('role-container');
    const select = document.getElementById('target-role-select');
    const description = document.getElementById('role-description');
    const skillsSection = document.getElementById('role-skills-section');
    const skillsList = document.getElementById('role-skills-list');
    const saveBtn = document.getElementById('save-role-btn');
    const backBtn = document.getElementById('back-profile-btn');
    const message = document.getElementById('role-message');

    let currentRoleId = user?.targetJobRole?.id ?? null;
    let requestNumber = 0;
    let saving = false;

    function showMessage(text, type) {
        message.textContent = text;
        message.className = `profile-message profile-${type}`;
        message.hidden = false;
    }

    function clearMessage() {
        message.hidden = true;
        message.textContent = '';
    }

    // Populate job roles from backend
    roles.forEach(role => {
        const option = document.createElement('option');

        option.value = String(role.id);
        option.textContent = role.name;

        select.appendChild(option);
    });

    async function loadSkills() {
        const requestId = ++requestNumber;
        const roleId = Number(select.value);

        clearMessage();

        skillsList.replaceChildren();
        skillsSection.hidden = true;
        description.textContent = '';
        saveBtn.disabled = true;

        if (!roleId) {
            return;
        }

        const role = roles.find(item => item.id === roleId);

        if (!role) {
            return;
        }

        description.textContent = role.description || '';

        skillsSection.hidden = false;
        skillsList.textContent = 'Loading skills...';

        try {
            const skills = await fetchRoleSkills(roleId);

            if (requestId !== requestNumber ||
                !container.isConnected) {
                return;
            }

            skillsList.replaceChildren();

            if (!Array.isArray(skills) || skills.length === 0) {
                skillsList.textContent = 'No skills available.';
                return;
            }

            skills.forEach(skill => {
                const row = document.createElement('div');
                row.className = 'role-skill-row';

                const name = document.createElement('span');
                name.textContent = skill.skillName;

                const score = document.createElement('strong');
                score.className = 'role-skill-score';
                score.textContent = `${skill.requiredScore}%`;

                row.append(name, score);
                skillsList.appendChild(row);
            });

            saveBtn.disabled = roleId === currentRoleId;

        } catch (error) {
            if (requestId !== requestNumber ||
                !container.isConnected) {
                return;
            }

            skillsList.replaceChildren();

            showMessage(
                error.message || 'Unable to load skills.',
                'error'
            );
        }
    }

    select.addEventListener('change', loadSkills);

    // Display previously saved job role
    if (currentRoleId) {
        select.value = String(currentRoleId);
        loadSkills();
    }

    // Save selected job role
    saveBtn.addEventListener('click', async () => {

        if (saving || !select.value) {
            return;
        }

        const roleId = Number(select.value);

        saving = true;
        saveBtn.disabled = true;
        backBtn.disabled = true;
        select.disabled = true;

        saveBtn.textContent = 'Saving...';
        clearMessage();

        try {
            await updateTargetRole(roleId);

            currentRoleId = roleId;

            if (!container.isConnected) {
                return;
            }

            showMessage(
                'Target job role updated successfully.',
                'success'
            );

        } catch (error) {
            showMessage(
                error.message || 'Unable to update job role.',
                'error'
            );

        } finally {
            saving = false;
            select.disabled = false;
            backBtn.disabled = false;
            saveBtn.disabled = Number(select.value) === currentRoleId;
            saveBtn.textContent = 'Save role';
        }
    });

    backBtn.addEventListener('click', () => {
        openProfile(showDialog);
    });
}