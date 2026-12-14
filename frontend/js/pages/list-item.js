document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('list-item');

  const params = new URLSearchParams(window.location.search);
  const editId = params.get('id');

  const ALLOWED_TYPES = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp', 'image/gif'];
  const MAX_FILES = 5;
  const MAX_BYTES = 5 * 1024 * 1024;

  let existingImages = [];
  let selectedFiles = [];

  const categorySelect = document.getElementById('categoryId');
  const cityInput = document.getElementById('city');
  const areaInput = document.getElementById('area');
  const loc = window.auth.getLocation();
  if (!editId) {
    if (loc.city) cityInput.value = loc.city;
    if (loc.area) areaInput.value = loc.area;
  }

  // Load categories
  try {
    const categories = await window.api.get('/categories');
    categories.forEach((c) => {
      const opt = document.createElement('option');
      opt.value = c.categoryId;
      opt.textContent = c.categoryName;
      categorySelect.appendChild(opt);
    });
  } catch (err) {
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
      document.getElementById('dailyRent').value = p.dailyRent;
      document.getElementById('securityDeposit').value = p.securityDeposit || 0;
      document.getElementById('condition').value = p.condition;
      cityInput.value = p.city;
      areaInput.value = p.area;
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

  const dropzone = document.getElementById('upload-dropzone');
  const fileInput = document.getElementById('image-input');
  dropzone.addEventListener('click', () => fileInput.click());

  fileInput.addEventListener('change', (e) => {
    const incoming = Array.from(e.target.files || []);
    for (const file of incoming) {
      if (existingImages.length + selectedFiles.length >= MAX_FILES) {
        window.utils.showToast('Maximum 5 images allowed per product', 'error');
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
    newGrid.innerHTML = selectedFiles.map((file, idx) => `
      <div class="preview-item">
        <img src="${URL.createObjectURL(file)}" alt="Preview">
        <button type="button" class="preview-remove" title="Remove photo" onclick="window.removeNewProductImg(${idx})">
          <i data-lucide="x" style="width:14px;height:14px"></i>
        </button>
      </div>
    `).join('');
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
    const dailyRent = Number(document.getElementById('dailyRent').value);
    const depositVal = document.getElementById('securityDeposit').value;
    const securityDeposit = depositVal ? Number(depositVal) : 0;
    const condition = document.getElementById('condition').value;
    const city = cityInput.value.trim();
    const area = areaInput.value.trim();
    const availableFrom = document.getElementById('availableFrom').value || null;
    const availableUntil = document.getElementById('availableUntil').value || null;

    if (!title || !catId || !desc || !dailyRent || !city || !area) {
      alertEl.textContent = 'Please complete all required fields marked with *.';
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
        dailyRent,
        securityDeposit,
        condition,
        city,
        area,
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
