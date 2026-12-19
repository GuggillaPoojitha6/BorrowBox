document.addEventListener('DOMContentLoaded', () => {
  window.bbTheme.set(window.bbTheme.get());
  document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
    btn.addEventListener('click', () => window.bbTheme.toggle());
  });
  window.utils.renderIcons();

  const params = new URLSearchParams(window.location.search);
  const tokenInput = document.getElementById('rp-token');
  if (params.get('token') && tokenInput) {
    tokenInput.value = params.get('token');
  }

  const alertEl = document.getElementById('rp-alert');
  document.getElementById('standalone-reset-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    alertEl.style.display = 'none';
    const newPassword = document.getElementById('rp-password').value;
    const confirmPassword = document.getElementById('rp-confirm').value;
    if (newPassword !== confirmPassword) {
      alertEl.className = 'alert alert-error';
      alertEl.textContent = 'Passwords do not match.';
      alertEl.style.display = 'block';
      return;
    }

    const btn = document.getElementById('rp-submit-btn');
    btn.disabled = true;
    btn.textContent = 'Updating...';
    try {
      await window.api.post('/auth/reset-password', {
        token: tokenInput.value.trim(),
        newPassword,
        confirmPassword
      });
      alertEl.className = 'alert alert-mint';
      alertEl.textContent = 'Password updated successfully! Redirecting to Sign In...';
      alertEl.style.display = 'block';
      setTimeout(() => { window.location.href = 'login.html'; }, 1000);
    } catch (err) {
      alertEl.className = 'alert alert-error';
      alertEl.textContent = err.message;
      alertEl.style.display = 'block';
      btn.disabled = false;
      btn.textContent = 'Reset Password';
    }
  });
});
