document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('home');

  function renderProfile(user) {
    window.auth.updateCachedUser(user);
    document.getElementById('profile-avatar-box').innerHTML = window.utils.renderAvatar(user, 72);
    document.getElementById('profile-display-name').textContent = user.fullName;
    document.getElementById('profile-display-email').textContent = user.email;
    document.getElementById('profile-created-at').textContent = 'Member since ' + window.utils.formatDate(user.createdAt);
    document.getElementById('prof-name').value = user.fullName || '';
    document.getElementById('prof-mobile').value = user.mobileNumber || '';
    document.getElementById('prof-city').value = user.city || '';
    document.getElementById('prof-area').value = user.area || '';
    document.getElementById('my-reviews-link').href = 'reviews.html?userId=' + user.userId;
  }

  try {
    const user = await window.api.get('/users/profile');
    renderProfile(user);
  } catch (err) {
    window.utils.showToast(err.message, 'error');
  }

  document.getElementById('upload-avatar-btn').addEventListener('click', async () => {
    const fileInput = document.getElementById('avatar-file');
    if (!fileInput.files || !fileInput.files.length) {
      window.utils.showToast('Please choose an image file first', 'error');
      return;
    }
    const fd = new FormData();
    fd.append('image', fileInput.files[0]);
    try {
      const updated = await window.api.upload('/users/profile-image', fd);
      renderProfile(updated);
      fileInput.value = '';
      window.utils.showToast('Profile photo updated!');
      window.navbar.render('home');
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  });

  document.getElementById('profile-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('save-profile-btn');
    btn.disabled = true;
    try {
      const city = document.getElementById('prof-city').value.trim();
      const area = document.getElementById('prof-area').value.trim();
      const updated = await window.api.put('/users/profile', {
        fullName: document.getElementById('prof-name').value.trim(),
        mobileNumber: document.getElementById('prof-mobile').value.trim(),
        city,
        area
      });
      localStorage.setItem('bb_city', city);
      localStorage.setItem('bb_area', area);
      renderProfile(updated);
      window.utils.showToast('Profile saved successfully');
      window.navbar.render('home');
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('password-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const newPassword = document.getElementById('new-pwd').value;
    const confirmPassword = document.getElementById('conf-pwd').value;
    if (newPassword !== confirmPassword) {
      window.utils.showToast('New passwords do not match', 'error');
      return;
    }
    const btn = document.getElementById('change-pwd-btn');
    btn.disabled = true;
    try {
      await window.api.put('/users/password', {
        currentPassword: document.getElementById('cur-pwd').value,
        newPassword,
        confirmPassword
      });
      document.getElementById('password-form').reset();
      window.utils.showToast('Password updated successfully');
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });
});
