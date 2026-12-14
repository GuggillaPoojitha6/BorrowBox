document.addEventListener('DOMContentLoaded', () => {
  window.utils.renderIcons();
  const alertEl = document.getElementById('admin-login-alert');

  document.getElementById('admin-login-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    alertEl.style.display = 'none';
    const btn = document.getElementById('admin-login-btn');
    btn.disabled = true;

    try {
      const data = await window.api.post('/auth/login', {
        email: document.getElementById('admin-email').value.trim(),
        password: document.getElementById('admin-password').value,
        rememberMe: false
      });

      if (!data.user.roles || !data.user.roles.includes('ADMIN')) {
        alertEl.textContent = 'Access denied: this account does not have Administrator privileges.';
        alertEl.style.display = 'block';
        btn.disabled = false;
        return;
      }

      window.auth.setSession(data.token, data.user);
      window.utils.showToast('Signed in to BorrowBox Admin');
      window.location.href = 'admin-dashboard.html';
    } catch (err) {
      alertEl.textContent = err.message;
      alertEl.style.display = 'block';
      btn.disabled = false;
    }
  });
});
