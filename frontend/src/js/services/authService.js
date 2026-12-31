import {
    API_CONFIG,
    API_ENDPOINTS
} from "./apiConfig.js";

// ==================================================
// TRAJEX - Authentication Service
// ==================================================

const KEY = "trajex.auth";
// ==================================================
// Authentication error handler
// ==================================================

function authRequired(message) {

    const error = new Error(message);

    error.status = 401;

    error.code = "AUTH_REQUIRED";

    return error;
}

// ==================================================
// Retrieve remaining session duration
// ==================================================

export function getSessionSecondsRemaining() {

    const session = readSession();

    if (!session) {
        return 0;
    }

    return Math.max(
        0,
        Math.ceil(
            (session.expiresAt - Date.now()) / 1000
        )
    );
}

// ==================================================
// 1. Logout and clear session
// ==================================================

export function logout() {

    sessionStorage.removeItem(KEY);
}

// ==================================================
// 2. Retrieve and validate session
// ==================================================

function readSession() {

    let session;

    try {

        session = JSON.parse(
            sessionStorage.getItem(KEY)
        );

    } catch {

        logout();

        return null;
    }

    if (
        typeof session?.token !== "string" ||
        !session.token.trim() ||
        !Number.isFinite(session.expiresAt) ||
        session.expiresAt <= Date.now()
    ) {

        logout();

        return null;
    }

    return session;
}

// ==================================================
// 3. Check login status
// ==================================================

export function isLoggedIn() {

    return readSession() !== null;
}

// ==================================================
// 4. Central API request handler
// ==================================================

export async function apiRequest(url, {

    method = "GET",

    body,

    auth = true,

    timeout = API_CONFIG.TIMEOUT

} = {}) {

    const target = new URL(url);

    const base = new URL(API_CONFIG.BASE_URL);

    // Restrict requests to the TRAJEX backend

    if (
        target.origin !== base.origin ||
        target.username || target.password ||
        !target.pathname.startsWith(base.pathname.replace(/\/+$/, "") + "/")
    ) {

        throw new Error(
            "Invalid TRAJEX API URL."
        );
    }

    const headers = {

        Accept: "application/json"

    };

    const session = auth ? readSession() : null;

    // Attach JWT for authenticated requests

    if (auth) {

                if (!session) {

            throw authRequired(
                "Please log in again to continue."
            );
        }

        headers.Authorization =
            "Bearer " + session.token;
    }

    // Set JSON content type when required

    if (body !== undefined) {

        headers["Content-Type"] =
            API_CONFIG.CONTENT_TYPE;
    }

    // Send API request

    const response = await fetch(target, {

        method,

        headers,

        body: JSON.stringify(body),

        signal: AbortSignal.timeout(timeout),

        redirect: "error",

        credentials: "omit"

    });

        // Handle expired or invalid JWT

    if (response.status === 401 && session) {
        const current = readSession();

        // Protect a newer login session

        if (current && current.token !== session.token) {

            const error = new Error(
                "Session changed. Refresh this page."
            );

            error.code = "SESSION_CHANGED";

            throw error;
        }

        if (current) {
            logout();
        }

        throw authRequired(
            "Your session ended. Please log in again."
        );
    }

    // Parse response

    const text = await response.text();

    let data = null;

    if (text) {

        try {

            data = JSON.parse(text);

        } catch {

            if (response.ok) {

                throw new Error(
                    "Unexpected server response."
                );
            }
        }
    }

    // Handle unsuccessful requests

    if (!response.ok) {

        const error = new Error(

            data?.message ||

            data?.error ||

            "Request failed (HTTP " +
                response.status + ")."

        );

        error.status = response.status;
        if (response.status === 429) {
            const header = response.headers.get("Retry-After")?.trim();
            const delay = header && /^\d+$/.test(header) ? Number(header) : 0;
            const seconds = delay || data?.retryAfterSeconds;
            if (Number.isSafeInteger(seconds) && seconds > 0 && seconds <= 86400) {
                error.retryAfterSeconds = seconds;
            }
        }

        throw error;
    }

    return data;
}

// ==================================================
// 5. Register new user
// ==================================================

export function register(fullName, email, password) {

    return apiRequest(
        API_ENDPOINTS.AUTH.REGISTER,
        {

            method: "POST",

            auth: false,

            body: {

                fullName: fullName.trim(),

                email: email.trim(),

                password

            }
        }
    );
}

// ==================================================
// 6. Login user and save JWT
// ==================================================

export async function login(email, password) {

    const startedAt = Date.now();

    const data = await apiRequest(
        API_ENDPOINTS.AUTH.LOGIN,
        {

            method: "POST",

            auth: false,

            body: {

                email: email.trim(),

                password

            }
        }
    );

    // Validate login response

    if (
        typeof data?.accessToken !== "string" ||
        !data.accessToken.trim() ||
        !Number.isFinite(data.expiresIn) ||
        data.expiresIn <= 0
    ) {

        throw new Error(
            "Invalid login response."
        );
    }

    // Save authenticated session

    sessionStorage.setItem(

        KEY,

        JSON.stringify({

            token: data.accessToken,

            expiresAt:
                startedAt + data.expiresIn * 1000

        })
    );

    return {

        userId: data.userId,

        fullName: data.fullName,

        role: data.role

    };
}

// ==================================================
// 7. Retrieve authenticated user profile
// ==================================================

export function getProfile() {

    return apiRequest(
        API_ENDPOINTS.USER.PROFILE
    );
}

// ==================================================
// 8. Forgot password
// ==================================================

export function forgotPassword(email) {

    return apiRequest(
        API_ENDPOINTS.AUTH.FORGOT_PASSWORD,
        {

            method: "POST",

            auth: false,

            body: {

                email: email.trim()

            }
        }
    );
}

// ==================================================
// 9. Reset password
// ==================================================

export function resetPassword(token, newPassword) {

    return apiRequest(
        API_ENDPOINTS.AUTH.RESET_PASSWORD,
        {

            method: "POST",

            auth: false,

            body: {

                token: token.trim(),

                newPassword

            }
        }
    );
}

// ==================================================
// 10. Protect authenticated pages
// ==================================================

export function requireAuth() {

    if (!isLoggedIn()) {

        window.location.replace(
            "/src/pages/login.html"
        );

        return false;
    }

    return true;
}

// ==================================================
// 11. Logout and redirect
// ==================================================

export function logoutAndRedirect() {

    logout();

    window.location.replace(
        "/src/pages/login.html"
    );
}
