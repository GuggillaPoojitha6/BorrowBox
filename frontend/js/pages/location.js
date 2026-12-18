document.addEventListener('DOMContentLoaded', () => {
  window.bbTheme.set(window.bbTheme.get());
  document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
    btn.addEventListener('click', () => window.bbTheme.toggle());
  });
  window.utils.renderIcons();

  const loc = window.auth.getLocation();
  const cityInput = document.getElementById('city-input');
  const areaInput = document.getElementById('area-input');
  const geoBtn = document.getElementById('geo-btn');
  const locationForm = document.getElementById('location-form');
  const skipBtn = document.getElementById('skip-location-btn');
  const areaDatalist = document.getElementById('area-suggestions');
  const areaChipsEl = document.getElementById('area-quick-chips');

  let selectedCoordinates =
    loc.latitude !== null && loc.longitude !== null
      ? { latitude: loc.latitude, longitude: loc.longitude }
      : null;

  // Restore previously saved location or default demo city Hyderabad.
  cityInput.value = loc.city || 'Hyderabad';
  if (loc.area) areaInput.value = loc.area;

  // Initialize Leaflet map centered on saved coords or Hyderabad default.
  if (window.borrowBoxMap) {
    window.borrowBoxMap.init('location-map', {
      latitude: selectedCoordinates ? selectedCoordinates.latitude : undefined,
      longitude: selectedCoordinates ? selectedCoordinates.longitude : undefined,
      popupText: 'Drag or click to adjust your approximate area',
      onChange: (coords) => {
        selectedCoordinates = {
          latitude: coords.latitude,
          longitude: coords.longitude
        };
      }
    });
  }

  let knownLocations = [];

  async function loadCityAreas(city) {
    if (!city) {
      areaDatalist.innerHTML = '';
      areaChipsEl.style.display = 'none';
      return;
    }
    try {
      const list = await window.api.get('/locations?city=' + encodeURIComponent(city));
      knownLocations = Array.isArray(list) ? list : [];
      areaDatalist.innerHTML = knownLocations
        .map((item) => `<option value="${window.utils.escapeHtml(item.area)}">`)
        .join('');

      if (knownLocations.length) {
        areaChipsEl.style.display = 'flex';
        areaChipsEl.innerHTML = knownLocations.slice(0, 8).map((item) => `
          <button type="button" class="city-chip" data-area="${window.utils.escapeHtml(item.area)}" data-lat="${item.latitude || ''}" data-lng="${item.longitude || ''}">
            ${window.utils.escapeHtml(item.area)}
          </button>
        `).join('');
        areaChipsEl.querySelectorAll('.city-chip').forEach((btn) => {
          btn.addEventListener('click', () => {
            areaChipsEl.querySelectorAll('.city-chip').forEach((c) => c.classList.remove('active'));
            btn.classList.add('active');
            areaInput.value = btn.dataset.area;
            if (btn.dataset.lat && btn.dataset.lng && window.borrowBoxMap) {
              const lat = Number(btn.dataset.lat);
              const lng = Number(btn.dataset.lng);
              selectedCoordinates = { latitude: lat, longitude: lng };
              window.borrowBoxMap.setLocation(lat, lng, 14);
            }
          });
        });
      } else {
        areaChipsEl.style.display = 'none';
      }
    } catch {
      areaChipsEl.style.display = 'none';
    }
  }

  // Popular city selection.
  document.querySelectorAll('#popular-cities .city-chip').forEach((chip) => {
    if (
      cityInput.value &&
      chip.dataset.city.toLowerCase() === cityInput.value.toLowerCase()
    ) {
      chip.classList.add('active');
    }

    chip.addEventListener('click', () => {
      document.querySelectorAll('#popular-cities .city-chip').forEach((item) => {
        item.classList.remove('active');
      });
      chip.classList.add('active');
      cityInput.value = chip.dataset.city;
      loadCityAreas(chip.dataset.city);
    });
  });

  cityInput.addEventListener('change', () => {
    loadCityAreas(cityInput.value.trim());
  });

  loadCityAreas(cityInput.value.trim());

  function proceedNext() {
    window.location.href = window.auth.isLoggedIn()
      ? 'home.html'
      : 'login.html';
  }

  // Save manually entered / map-selected location.
  locationForm.addEventListener('submit', async (event) => {
    event.preventDefault();

    const city = cityInput.value.trim();
    const area = areaInput.value.trim();

    if (!city) {
      window.utils.showToast('Please enter your city.', 'error');
      cityInput.focus();
      return;
    }

    const submitBtn = locationForm.querySelector('button[type="submit"]');
    submitBtn.disabled = true;

    try {
      await window.auth.saveLocation(
        city,
        area,
        selectedCoordinates ? selectedCoordinates.latitude : null,
        selectedCoordinates ? selectedCoordinates.longitude : null
      );

      window.utils.showToast(`Location set to ${city}`);
      proceedNext();
    } catch (error) {
      window.utils.showToast(
        error.message || 'Unable to save your location.',
        'error'
      );
      submitBtn.disabled = false;
    }
  });

  // Skip location selection.
  skipBtn.addEventListener('click', () => {
    window.auth.skipLocation();
    proceedNext();
  });

  // Detect current location using browser geolocation (only with permission).
  geoBtn.addEventListener('click', () => {
    if (!navigator.geolocation) {
      window.utils.showToast(
        'Geolocation is unavailable. Please select your city manually.',
        'error'
      );
      return;
    }

    geoBtn.disabled = true;
    geoBtn.innerHTML =
      '<div class="spinner" style="width:16px;height:16px"></div> Detecting...';

    navigator.geolocation.getCurrentPosition(
      (position) => {
        const latitude = position.coords.latitude;
        const longitude = position.coords.longitude;

        selectedCoordinates = { latitude, longitude };

        if (window.borrowBoxMap) {
          window.borrowBoxMap.setLocation(latitude, longitude, 15);
        }

        window.utils.showToast(
          'Location detected! Please confirm your city and area name.'
        );

        restoreGeoButton();
      },
      (error) => {
        let message = 'Unable to detect your location. Please select it manually.';

        if (error.code === error.PERMISSION_DENIED) {
          message = 'Location permission denied. Please select your city and area manually.';
        } else if (error.code === error.TIMEOUT) {
          message = 'Location request timed out. Please try again or enter manually.';
        }

        window.utils.showToast(message, 'error');
        restoreGeoButton();
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 0
      }
    );
  });

  function restoreGeoButton() {
    geoBtn.disabled = false;
    geoBtn.innerHTML =
      '<i data-lucide="crosshair" style="width:16px;height:16px"></i> Use my location';
    window.utils.renderIcons();
  }
});
