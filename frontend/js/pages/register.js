document.addEventListener('DOMContentLoaded', () => {
  const illEl = document.getElementById('exchange-illustration');
  if (illEl) illEl.innerHTML = window.utils.getExchangeIllustrationSvg();
  window.utils.renderIcons();

  const alertEl = document.getElementById('register-alert');
  document.getElementById('register-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    alertEl.style.display = 'none';

    const fullName = document.getElementById('fullName').value.trim();
    const email = document.getElementById('email').value.trim();
    const mobileNumber = document.getElementById('mobileNumber').value.trim();
    const password = document.getElementById('password').value;
    const confirmPassword = document.getElementById('confirmPassword').value;
    const acceptTerms = document.getElementById('acceptTerms').checked;

    if (password !== confirmPassword) {
      alertEl.textContent = 'Passwords do not match.';
      alertEl.style.display = 'block';
      return;
    }
    if (!acceptTerms) {
      alertEl.textContent = 'Please accept the Terms and Conditions.';
      alertEl.style.display = 'block';
      return;
    }

    const loc = window.auth.getLocation();
    const btn = document.getElementById('register-submit-btn');
    btn.disabled = true;
    btn.textContent = 'Creating account...';

    try {
      const data = await window.api.post('/auth/register', {
        fullName,
        email,
        mobileNumber,
        password,
        confirmPassword,
        acceptTerms,
        city: loc.city || null,
        area: loc.area || null
      });
      window.auth.setSession(data.token, data.user);
      window.utils.showToast('Account created successfully!');
      window.location.href = 'role-select.html';
    } catch (err) {
      alertEl.textContent = err.message;
      alertEl.style.display = 'block';
      btn.disabled = false;
      btn.textContent = 'Create Account';
    }
  });
});
