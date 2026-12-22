// Shared helpers for calling the backend API.

async function api(path, options = {}) {
    const headers = { 'Content-Type': 'application/json' };
    const token = sessionStorage.getItem('token');
    if (token) {
        headers.Authorization = `Bearer ${token}`;
    }

    const response = await fetch(path, { ...options, headers });

    // An expired or invalid token sends the user back to the login page.
    if (response.status === 401 && !path.startsWith('/api/auth/')) {
        logout();
    }

    const text = await response.text();
    const body = text ? JSON.parse(text) : null;
    if (!response.ok) {
        const error = new Error(body?.detail || `Request failed (${response.status})`);
        error.fields = body?.errors || {};
        throw error;
    }
    return body;
}

function logout() {
    sessionStorage.clear();
    window.location.href = '/login';
}

function showAlert(element, message, type = 'danger') {
    element.textContent = message;
    element.className = `alert alert-${type}`;
}

function hideAlert(element) {
    element.className = 'alert d-none';
}

function clearFieldErrors(form) {
    form.querySelectorAll('.is-invalid').forEach(input => input.classList.remove('is-invalid'));
}

// Shows each validation message from the API under its input.
function showFieldErrors(form, errors) {
    Object.entries(errors).forEach(([field, message]) => {
        const input = form.elements[field];
        if (input) {
            input.classList.add('is-invalid');
            input.nextElementSibling.textContent = message;
        }
    });
}
