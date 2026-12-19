document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  if (!window.auth.ensureProfileComplete()) return;
  localStorage.setItem('bb_active_role', 'OWNER');
  await window.navbar.render('add-listing');

  const params = new URLSearchParams(window.location.search);
  const editId = params.get('id');

  const ALLOWED_TYPES = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp', 'image/gif'];
  const MAX_FILES = 6;
  const MAX_BYTES = 5 * 1024 * 1024;

  let existingImages = [];
  let selectedFiles = [];
  let previewObjectUrls = [];
  let selectedCoords = null;

  const categorySelect = document.getElementById('categoryId');
  const cityInput = document.getElementById('city');
  const areaInput = document.getElementById('area');
  const pricingPeriodSelect = document.getElementById('pricingPeriod');
  const dailyRentLabel = document.getElementById('daily-rent-label');
  const dailyRentInput = document.getElementById('dailyRent');
  const weeklyRentInput = document.getElementById('weeklyRent');
  const coordsHint = document.getElementById('item-coords-hint');

  const loc = window.auth.getLocation();
  if (!editId) {
    cityInput.value = loc.city || 'Hyderabad';
    if (loc.area) areaInput.value = loc.area;
    if (loc.latitude !== null && loc.longitude !== null) {
      selectedCoords = { latitude: loc.latitude, longitude: loc.longitude };
    }
  }

  function updateCoordsHint() {
    if (!coordsHint) return;
    if (selectedCoords) {
      coordsHint.textContent = `Pinned: ${selectedCoords.latitude.toFixed(4)}, ${selectedCoords.longitude.toFixed(4)} (approximate area shown publicly until booking approval).`;
    }
  }

  function initItemMap(lat, lng) {
    if (!window.borrowBoxMap) return;
    window.borrowBoxMap.init('item-location-map', {
      latitude: lat,
      longitude: lng,
      popupText: 'Item pickup area',
      onChange: (coords) => {
        selectedCoords = coords;
        updateCoordsHint();
      }
    });
  }

  pricingPeriodSelect.addEventListener('change', () => {
    const isWeek = pricingPeriodSelect.value === 'WEEK';
    dailyRentLabel.textContent = isWeek
      ? '8. Reference Daily Rate / Weekly Rate (₹) *'
      : '8. Daily Rental Price (₹) *';
    if (isWeek && !weeklyRentInput.value && dailyRentInput.value) {
      weeklyRentInput.value = (Number(dailyRentInput.value) * 6).toFixed(2);
    }
  });

  // Load categories sorted by marketplace priority (no hardcoded IDs)
  try {
    const rawCats = await window.api.get('/categories');
    const categories = window.utils.sortCategoriesByPriority(rawCats || []);
    categories.forEach((c) => {
      const opt = document.createElement('option');
      opt.value = c.categoryId;
      opt.textContent = c.categoryName;
      categorySelect.appendChild(opt);
    });
  } catch {
    window.utils.showToast('Failed to load categories', 'error');
  }

  // Edit mode preload
  if (editId) {
    document.getElementById('form-page-title').textContent = 'Edit Product Listing';
    document.getElementById('publish-btn').textContent = 'Save & Publish';
    try {
      const p = await window.api.get('/products/' + editId);
      document.getElementById('title').value = p.title;
      categorySelect.value = p.category.categoryId;
      document.getElementById('description').value = p.description;
      document.getElementById('highlights').value = (p.highlightsList || []).join(', ');
      pricingPeriodSelect.value = p.pricingPeriod || 'DAY';
      dailyRentInput.value = p.dailyRent;
      if (p.weeklyRent) weeklyRentInput.value = p.weeklyRent;
      document.getElementById('securityDeposit').value = p.securityDeposit || 0;
      document.getElementById('condition').value = p.condition;
      cityInput.value = p.city;
      areaInput.value = p.area;
      document.getElementById('pickupAddress').value = p.pickupAddress || '';
      if (p.latitude != null && p.longitude != null) {
        selectedCoords = { latitude: Number(p.latitude), longitude: Number(p.longitude) };
        updateCoordsHint();
      }
      if (p.availabilities && p.availabilities.length) {
        const open = p.availabilities.find((a) => a.available) || p.availabilities[0];
        document.getElementById('availableFrom').value = open.startDate;
        document.getElementById('availableUntil').value = open.endDate;
      }
      existingImages = p.images || [];
      renderPreviews();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  }

  initItemMap(
    selectedCoords ? selectedCoords.latitude : undefined,
    selectedCoords ? selectedCoords.longitude : undefined
  );
  updateCoordsHint();

  const geoBtn = document.getElementById('item-geo-btn');
  if (geoBtn) {
    geoBtn.addEventListener('click', () => {
      if (!navigator.geolocation) {
        window.utils.showToast('Geolocation unavailable. Drag the map pin manually.', 'error');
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
          window.utils.showToast('Map pin moved to your current location');
          geoBtn.disabled = false;
        },
        () => {
          window.utils.showToast('Location permission denied. Drag the pin manually.', 'error');
          geoBtn.disabled = false;
        },
        { enableHighAccuracy: true, timeout: 10000 }
      );
    });
  }

  const dropzone = document.getElementById('upload-dropzone');
  const fileInput = document.getElementById('image-input');
  dropzone.addEventListener('click', () => fileInput.click());

  fileInput.addEventListener('change', (e) => {
    const incoming = Array.from(e.target.files || []);
    for (const file of incoming) {
      if (existingImages.length + selectedFiles.length >= MAX_FILES) {
        window.utils.showToast(`Maximum ${MAX_FILES} images allowed per product`, 'error');
        break;
      }
      if (!ALLOWED_TYPES.includes(file.type.toLowerCase())) {
        window.utils.showToast(`Unsupported format: ${file.name}. Use JPG, PNG, WEBP, or GIF.`, 'error');
        continue;
      }
      if (file.size > MAX_BYTES) {
        window.utils.showToast(`${file.name} exceeds 5 MB limit`, 'error');
        continue;
      }
      selectedFiles.push(file);
    }
    fileInput.value = '';
    renderPreviews();
  });

  function renderPreviews() {
    previewObjectUrls.forEach((u) => URL.revokeObjectURL(u));
    previewObjectUrls = [];

    const existingGrid = document.getElementById('existing-images-grid');
    existingGrid.innerHTML = existingImages.map((img) => `
      <div class="preview-item">
        <img src="${window.utils.escapeHtml(window.api.resolveAssetUrl(img.imageUrl))}" alt="Product photo">
        <button type="button" class="preview-remove" title="Remove photo" onclick="window.removeExistingProductImg(${img.imageId})">
          <i data-lucide="x" style="width:14px;height:14px"></i>
        </button>
      </div>
    `).join('');

    const newGrid = document.getElementById('new-images-grid');
    newGrid.innerHTML = selectedFiles.map((file, idx) => {
      const objUrl = URL.createObjectURL(file);
      previewObjectUrls.push(objUrl);
      return `
        <div class="preview-item">
          <img src="${objUrl}" alt="Preview">
          <button type="button" class="preview-remove" title="Remove photo" onclick="window.removeNewProductImg(${idx})">
            <i data-lucide="x" style="width:14px;height:14px"></i>
          </button>
        </div>
      `;
    }).join('');
    window.utils.renderIcons();
  }

  window.removeNewProductImg = (idx) => {
    selectedFiles.splice(idx, 1);
    renderPreviews();
  };

  window.removeExistingProductImg = async (imageId) => {
    if (!editId) return;
    try {
      const updated = await window.api.delete(`/products/${editId}/images/${imageId}`);
      existingImages = updated.images || [];
      renderPreviews();
      window.utils.showToast('Photo removed');
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  async function submitListing(status) {
    const alertEl = document.getElementById('list-item-alert');
    alertEl.style.display = 'none';

    const title = document.getElementById('title').value.trim();
    const catId = Number(categorySelect.value);
    const desc = document.getElementById('description').value.trim();
    const highlights = document.getElementById('highlights').value.trim() || null;
    const pricingPeriod = pricingPeriodSelect.value || 'DAY';
    const dailyRent = Number(dailyRentInput.value);
    const weeklyVal = weeklyRentInput.value;
    const weeklyRent = weeklyVal ? Number(weeklyVal) : null;
    const depositVal = document.getElementById('securityDeposit').value;
    const securityDeposit = depositVal ? Number(depositVal) : 0;
    const condition = document.getElementById('condition').value;
    const city = cityInput.value.trim();
    const area = areaInput.value.trim();
    const pickupAddress = document.getElementById('pickupAddress').value.trim() || null;
    const availableFrom = document.getElementById('availableFrom').value || null;
    const availableUntil = document.getElementById('availableUntil').value || null;

    if (!title || title.length < 3 || !catId || !desc || desc.length < 10 || !dailyRent || dailyRent < 1 || !city || !area) {
      alertEl.textContent = 'Please complete all required fields (title min 3 chars, description min 10 chars, valid price, city & area).';
      alertEl.style.display = 'block';
      return;
    }

    if (availableFrom && availableUntil && availableUntil < availableFrom) {
      alertEl.textContent = 'Available Until date cannot be earlier than Available From date.';
      alertEl.style.display = 'block';
      return;
    }

    const publishBtn = document.getElementById('publish-btn');
    const draftBtn = document.getElementById('save-draft-btn');
    publishBtn.disabled = true;
    draftBtn.disabled = true;

    try {
      const payload = {
        title,
        categoryId: catId,
        description: desc,
        highlights,
        pricingPeriod,
        dailyRent,
        weeklyRent,
        securityDeposit,
        condition,
        city,
        area,
        pickupAddress,
        latitude: selectedCoords ? selectedCoords.latitude : null,
        longitude: selectedCoords ? selectedCoords.longitude : null,
        status,
        availableFrom,
        availableUntil
      };

      const saved = editId
        ? await window.api.put('/products/' + editId, payload)
        : await window.api.post('/products', payload);

      if (selectedFiles.length > 0) {
        const fd = new FormData();
        selectedFiles.forEach((f) => fd.append('images', f));
        await window.api.upload(`/products/${saved.productId}/images`, fd);
      }

      window.utils.showToast(status === 'DRAFT' ? 'Listing saved as draft!' : 'Listing published!');
      setTimeout(() => { window.location.href = 'my-listings.html'; }, 700);
    } catch (err) {
      alertEl.textContent = err.message;
      alertEl.style.display = 'block';
      publishBtn.disabled = false;
      draftBtn.disabled = false;
    }
  }

  document.getElementById('list-item-form').addEventListener('submit', (e) => {
    e.preventDefault();
    submitListing('ACTIVE');
  });

  document.getElementById('save-draft-btn').addEventListener('click', () => {
    submitListing('DRAFT');
  });
});
