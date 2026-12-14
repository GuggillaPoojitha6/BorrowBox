document.addEventListener('DOMContentLoaded', () => {
  window.utils.renderIcons();
  const loc = window.auth.getLocation();
  const cityInput = document.getElementById('city-input');
  const areaInput = document.getElementById('area-input');

  if (loc.city) cityInput.value = loc.city;
  if (loc.area) areaInput.value = loc.area;

  document.querySelectorAll('.city-chip').forEach((chip) => {
    if (loc.city && chip.dataset.city.toLowerCase() === loc.city.toLowerCase()) {
      chip.classList.add('active');
    }
    chip.addEventListener('click', () => {
      document.querySelectorAll('.city-chip').forEach((c) => c.classList.remove('active'));
      chip.classList.add('active');
      cityInput.value = chip.dataset.city;
    });
  });

  function proceedNext() {
    if (window.auth.isLoggedIn()) {
      window.location.href = 'home.html';
    } else {
      window.location.href = 'login.html';
    }
  }

  document.getElementById('location-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const city = cityInput.value.trim();
    const area = areaInput.value.trim();
    try {
      await window.auth.saveLocation(city, area);
      window.utils.showToast(city ? `Location set to ${city}` : 'Location saved');
      proceedNext();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  });

  document.getElementById('skip-location-btn').addEventListener('click', () => {
    window.auth.skipLocation();
    proceedNext();
  });

  document.getElementById('geo-btn').addEventListener('click', () => {
    const btn = document.getElementById('geo-btn');
    if (!navigator.geolocation) {
      window.utils.showToast('Browser geolocation is unavailable. Please select a city manually.', 'error');
      return;
    }
    btn.disabled = true;
    btn.innerHTML = '<div class="spinner" style="width:16px;height:16px"></div> Detecting...';
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        try {
          const lat = pos.coords.latitude.toFixed(4);
          const lon = pos.coords.longitude.toFixed(4);
          cityInput.value = cityInput.value.trim() || 'Bengaluru';
          areaInput.value = `Near ${lat}, ${lon}`;
          window.utils.showToast('Location coordinates captured! Confirm or edit your city name.');
        } finally {
          btn.disabled = false;
          btn.innerHTML = '<i data-lucide="crosshair" style="width:16px;height:16px"></i> Use my location';
          window.utils.renderIcons();
        }
      },
      () => {
        btn.disabled = false;
        btn.innerHTML = '<i data-lucide="crosshair" style="width:16px;height:16px"></i> Use my location';
        window.utils.renderIcons();
        window.utils.showToast('Location permission denied. Please choose your city above.', 'error');
      },
      { timeout: 6000 }
    );
  });
});
