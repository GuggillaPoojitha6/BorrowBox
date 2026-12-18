document.addEventListener('DOMContentLoaded', () => {
  const brandLink = document.getElementById('login-brand-link');
  if (brandLink) brandLink.href = '../index.html';

  window.bbTheme.set(window.bbTheme.get());
  document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
    btn.addEventListener('click', () => window.bbTheme.toggle());
  });
  window.utils.initBackgroundParallax();
  window.utils.renderIcons();

  const params = new URLSearchParams(window.location.search);
  const alertEl = document.getElementById('login-alert');
  if (params.get('expired') === '1') {
    alertEl.textContent = 'Your session expired. Please sign in again.';
    alertEl.style.display = 'block';
  }

  const pwdInput = document.getElementById('password');
  const toggleBtn = document.getElementById('toggle-pwd-btn');
  toggleBtn.addEventListener('click', () => {
    const isHidden = pwdInput.type === 'password';
    pwdInput.type = isHidden ? 'text' : 'password';
    toggleBtn.innerHTML = `<i data-lucide="${isHidden ? 'eye-off' : 'eye'}" style="width:18px;height:18px"></i>`;
    window.utils.renderIcons();
  });

  document.getElementById('login-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    alertEl.style.display = 'none';
    const btn = document.getElementById('login-submit-btn');
    btn.disabled = true;
    btn.innerHTML = '<span>Signing in...</span>';

    try {
      const data = await window.api.post('/auth/login', {
        email: document.getElementById('email').value.trim(),
        password: pwdInput.value,
        rememberMe: document.getElementById('remember-me').checked
      });
      window.auth.setSession(data.token, data.user);
      window.utils.showToast('Welcome back, ' + data.user.fullName + '!');

      if (window.auth.isAdmin()) {
        window.location.href = 'admin-dashboard.html';
        return;
      }

      const activeRole = localStorage.getItem('bb_active_role') || (data.user && data.user.preferredRole);
      if (activeRole === 'OWNER') {
        window.location.href = 'owner-dashboard.html';
      } else if (activeRole === 'BORROWER') {
        window.location.href = 'home.html';
      } else {
        window.location.href = 'role-select.html';
      }
    } catch (err) {
      alertEl.textContent = err.message;
      alertEl.style.display = 'block';
      btn.disabled = false;
      btn.innerHTML = '<span>Sign In</span><i data-lucide="arrow-right" style="width:18px;height:18px"></i>';
      window.utils.renderIcons();
    }
  });
});
