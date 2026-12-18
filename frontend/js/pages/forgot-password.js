document.addEventListener('DOMContentLoaded', () => {
  window.bbTheme.set(window.bbTheme.get());
  document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
    btn.addEventListener('click', () => window.bbTheme.toggle());
  });
  window.utils.renderIcons();
  const alertEl = document.getElementById('fp-alert');
  const resetForm = document.getElementById('reset-form');

  document.getElementById('forgot-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('fp-send-btn');
    btn.disabled = true;
    try {
      const data = await window.api.post('/auth/forgot-password', {
        email: document.getElementById('fp-email').value.trim()
      });
      alertEl.className = 'alert alert-mint';
      alertEl.innerHTML = window.utils.escapeHtml(data.info) +
        (data.resetToken ? `<br><strong>Recovery Code:</strong> <code>${window.utils.escapeHtml(data.resetToken)}</code>` : '');
      alertEl.style.display = 'block';
      if (data.resetToken) {
        document.getElementById('reset-token').value = data.resetToken;
      }
      resetForm.style.display = 'block';
    } catch (err) {
      alertEl.className = 'alert alert-error';
      alertEl.textContent = err.message;
      alertEl.style.display = 'block';
    } finally {
      btn.disabled = false;
    }
  });

  resetForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const newPassword = document.getElementById('reset-password').value;
    const confirmPassword = document.getElementById('reset-confirm').value;
    if (newPassword !== confirmPassword) {
      window.utils.showToast('Passwords do not match', 'error');
      return;
    }
    const btn = document.getElementById('reset-submit-btn');
    btn.disabled = true;
    try {
      await window.api.post('/auth/reset-password', {
        token: document.getElementById('reset-token').value.trim(),
        newPassword,
        confirmPassword
      });
      window.utils.showToast('Password reset successfully! Please sign in.');
      setTimeout(() => { window.location.href = 'login.html'; }, 1000);
    } catch (err) {
      window.utils.showToast(err.message, 'error');
      btn.disabled = false;
    }
  });
});
