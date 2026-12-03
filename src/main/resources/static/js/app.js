const csrf = () => document.cookie.split('; ').find(x => x.startsWith('XSRF-TOKEN='))?.split('=').slice(1).join('=');
document.addEventListener('DOMContentLoaded', () => {
    const form = document.getElementById('loginForm');
    if (form) form.addEventListener('submit', async event => {
        event.preventDefault();
        if (!form.reportValidity()) return;
        const data = new FormData(form), errorBox = document.getElementById('loginError');
        const button = form.querySelector('button[type="submit"],button:not([type])');
        button.disabled = true;
        try {
            await window.AssetSphereApi.post('/auth/login', {
                username: data.get('username'),
                password: data.get('password')
            });
            location.href = '/workspace';
        } catch (error) {
            errorBox.textContent = error.message;
            errorBox.hidden = false;
        } finally {
            button.disabled = false;
        }
    });
    const out = document.getElementById('logoutButton');
    if (out) out.addEventListener('click', async () => {
        try {
            await window.AssetSphereApi.post('/auth/logout', {});
        } finally {
            location.href = '/login';
        }
    });
    const register = document.getElementById('registerForm');
    if (register) register.addEventListener('submit', async event => {
        event.preventDefault();
        if (!register.reportValidity()) return;
        const data = new FormData(register), errorBox = document.getElementById('registerError');
        const button = register.querySelector('button[type="submit"],button:not([type])');
        if (data.get('password') !== data.get('confirmPassword')) {
            errorBox.textContent = 'The passwords do not match.';
            errorBox.hidden = false;
            return;
        }
        button.disabled = true;
        try {
            await window.AssetSphereApi.post('/auth/register', {
                username: data.get('username'), email: data.get('email'), password: data.get('password'),
                confirmPassword: data.get('confirmPassword'), employeeNumber: data.get('employeeNumber'),
                fullName: data.get('fullName'), departmentId: data.get('departmentId') || null
            });
            location.href = '/workspace';
        } catch (error) {
            errorBox.textContent = error.message;
            errorBox.hidden = false;
        } finally {
            button.disabled = false;
        }
    });
});
