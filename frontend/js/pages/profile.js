document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('profile');

  const params = new URLSearchParams(window.location.search);
  const redirectBack = params.get('redirect');
  if (params.get('complete') === '1') {
    window.utils.showToast('Please complete your full name, mobile number, and city before continuing.', 'error');
  }

  let selectedCoords = null;

  function updateCoordsHint() {
    const hint = document.getElementById('prof-coords-hint');
    if (!hint) return;
    if (selectedCoords) {
      hint.textContent = `Selected coordinates: ${selectedCoords.latitude.toFixed(4)}, ${selectedCoords.longitude.toFixed(4)} (kept private)`;
    } else {
      hint.textContent = 'Click or drag the marker to update coordinates. Exact coordinates are never shown publicly.';
    }
  }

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

    if (user.latitude != null && user.longitude != null) {
      selectedCoords = { latitude: Number(user.latitude), longitude: Number(user.longitude) };
    }
    updateCoordsHint();

    if (window.borrowBoxMap) {
      window.borrowBoxMap.init('profile-map', {
        latitude: selectedCoords ? selectedCoords.latitude : undefined,
        longitude: selectedCoords ? selectedCoords.longitude : undefined,
        popupText: 'Your area pin',
        onChange: (coords) => {
          selectedCoords = coords;
          updateCoordsHint();
        }
      });
    }
  }

  try {
    const user = await window.api.get('/users/profile');
    renderProfile(user);
  } catch (err) {
    window.utils.showToast(err.message, 'error');
  }

  const geoBtn = document.getElementById('prof-geo-btn');
  if (geoBtn) {
    geoBtn.addEventListener('click', () => {
      if (!navigator.geolocation) {
        window.utils.showToast('Geolocation is unavailable. Please enter your city manually.', 'error');
        return;
      }
      geoBtn.disabled = true;
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          selectedCoords = { latitude: pos.coords.latitude, longitude: pos.coords.longitude };
          if (window.borrowBoxMap) {
            window.borrowBoxMap.setLocation(selectedCoords.latitude, selectedCoords.longitude, 15);
          }
          updateCoordsHint();
          window.utils.showToast('Map pin updated to your current location');
          geoBtn.disabled = false;
        },
        () => {
          window.utils.showToast('Location permission denied or unavailable. Use the map or type manually.', 'error');
          geoBtn.disabled = false;
        },
        { enableHighAccuracy: true, timeout: 10000 }
      );
    });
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
      window.navbar.render('profile');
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
        area,
        latitude: selectedCoords ? selectedCoords.latitude : null,
        longitude: selectedCoords ? selectedCoords.longitude : null
      });
      localStorage.setItem('bb_city', city);
      localStorage.setItem('bb_area', area);
      if (selectedCoords) {
        localStorage.setItem('bb_latitude', String(selectedCoords.latitude));
        localStorage.setItem('bb_longitude', String(selectedCoords.longitude));
      }
      renderProfile(updated);
      window.utils.showToast('Profile saved successfully');
      window.navbar.render('profile');
      if (redirectBack && redirectBack.startsWith(window.location.origin)) {
        setTimeout(() => { window.location.href = redirectBack; }, 650);
      }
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
