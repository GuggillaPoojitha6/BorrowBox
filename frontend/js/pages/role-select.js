document.addEventListener('DOMContentLoaded', () => {
  if (!window.auth.requireAuth()) return;

  window.bbTheme.set(window.bbTheme.get());
  document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
    btn.addEventListener('click', () => window.bbTheme.toggle());
  });
  window.utils.renderIcons();

  document.getElementById('choose-owner-btn').addEventListener('click', () => {
    window.auth.setActiveRole('OWNER', true);
  });

  document.getElementById('choose-borrower-btn').addEventListener('click', () => {
    window.auth.setActiveRole('BORROWER', true);
  });

  const logoutBtn = document.getElementById('role-logout-btn');
  if (logoutBtn) {
    logoutBtn.addEventListener('click', () => window.auth.logout(false));
  }
});
