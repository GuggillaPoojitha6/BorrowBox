document.addEventListener('DOMContentLoaded', () => {
  const illEl = document.getElementById('exchange-illustration');
  if (illEl) illEl.innerHTML = window.utils.getExchangeIllustrationSvg();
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
    btn.textContent = 'Signing in...';

    try {
      const data = await window.api.post('/auth/login', {
        email: document.getElementById('email').value.trim(),
        password: pwdInput.value,
        rememberMe: document.getElementById('remember-me').checked
      });
      window.auth.setSession(data.token, data.user);
      window.utils.showToast('Welcome back, ' + data.user.fullName + '!');
      window.location.href = 'role-select.html';
    } catch (err) {
      alertEl.textContent = err.message;
      alertEl.style.display = 'block';
      btn.disabled = false;
      btn.textContent = 'Sign In';
    }
  });
});
