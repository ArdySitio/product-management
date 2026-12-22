const authForm = document.getElementById('authForm');
const alertBox = document.getElementById('alert');

authForm.addEventListener('submit', async event => {
    event.preventDefault();
    hideAlert(alertBox);
    clearFieldErrors(authForm);

    // The clicked button decides between login and register.
    const action = event.submitter?.value || 'login';
    try {
        const result = await api(`/api/auth/${action}`, {
            method: 'POST',
            body: JSON.stringify({
                username: authForm.elements.username.value,
                password: authForm.elements.password.value
            })
        });
        sessionStorage.setItem('token', result.token);
        sessionStorage.setItem('username', result.username);
        window.location.href = '/products';
    } catch (error) {
        showAlert(alertBox, error.message);
        showFieldErrors(authForm, error.fields || {});
    }
});
