document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('home');

  document.getElementById('choose-owner-btn').addEventListener('click', () => {
    window.auth.setActiveRole('OWNER', true);
  });

  document.getElementById('choose-borrower-btn').addEventListener('click', () => {
    window.auth.setActiveRole('BORROWER', true);
  });
});
