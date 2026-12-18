document.addEventListener('DOMContentLoaded', () => {
  window.bbTheme.set(window.bbTheme.get());
  document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
    btn.addEventListener('click', () => window.bbTheme.toggle());
  });
  window.utils.renderIcons();
  const alertEl = document.getElementById('admin-login-alert');
  const params = new URLSearchParams(window.location.search);
  if (params.get('expired') === '1') {
    alertEl.textContent = 'Your admin session expired. Please sign in again.';
    alertEl.style.display = 'block';
  }

  document.getElementById('admin-login-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    alertEl.style.display = 'none';
    const btn = document.getElementById('admin-login-btn');
    btn.disabled = true;
    btn.textContent = 'Signing in...';

    try {
      const data = await window.api.post('/auth/admin/login', {
        email: document.getElementById('admin-email').value.trim(),
        password: document.getElementById('admin-password').value,
        rememberMe: false
      });

      if (!data.user.roles || !data.user.roles.includes('ADMIN')) {
        alertEl.textContent = 'Access denied: this account does not have Administrator privileges.';
        alertEl.style.display = 'block';
        btn.disabled = false;
        btn.textContent = 'Sign In to Admin Dashboard';
        return;
      }

      window.auth.setSession(data.token, data.user, { adminPortal: true });
      window.utils.showToast('Signed in to BorrowBox Admin');
      window.location.href = 'admin-dashboard.html';
    } catch (err) {
      alertEl.textContent = err.message;
      alertEl.style.display = 'block';
      btn.disabled = false;
      btn.textContent = 'Sign In to Admin Dashboard';
    }
  });
});
