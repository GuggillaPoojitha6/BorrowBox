document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('home');

  let currentStatus = 'ACTIVE';
  const grid = document.getElementById('my-listings-grid');

  async function loadListings() {
    grid.innerHTML = '<div class="spinner-wrap" style="grid-column:1/-1"><div class="spinner"></div><span>Loading your listings...</span></div>';
    try {
      const res = await window.api.get(`/products/owner/my-listings?status=${currentStatus}&page=0&size=50`);
      const items = (res && res.items) || [];
      if (!items.length) {
        grid.innerHTML = `
          <div class="empty-state" style="grid-column:1/-1">
            <div class="empty-state-icon"><i data-lucide="boxes" style="width:26px;height:26px"></i></div>
            <h3>No ${currentStatus.toLowerCase()} listings</h3>
            <p>Create a new listing or switch tabs to view your other items.</p>
            <a href="list-item.html" class="btn btn-primary btn-sm">List an Item</a>
          </div>
        `;
      } else {
        grid.innerHTML = items.map((p) => {
          const imgUrl = p.images && p.images.length ? window.api.resolveAssetUrl(p.images[0].imageUrl) : '';
          const toggleTarget = p.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE';
          const toggleLabel = p.status === 'ACTIVE' ? 'Pause' : 'Activate';
          return `
            <article class="product-card">
              <div class="product-card-media">
                <a href="product-details.html?id=${p.productId}">
                  ${imgUrl
                    ? `<img src="${window.utils.escapeHtml(imgUrl)}" alt="${window.utils.escapeHtml(p.title)}">`
                    : `<div class="product-card-placeholder"><i data-lucide="package" style="width:38px;height:38px"></i></div>`
                  }
                </a>
                <span class="condition-chip">${window.utils.escapeHtml(p.status)}</span>
              </div>
              <div class="product-card-body">
                <h3 class="product-card-title">${window.utils.escapeHtml(p.title)}</h3>
                <div class="product-card-loc">
                  <i data-lucide="map-pin" style="width:14px;height:14px;color:var(--accent)"></i>
                  <span>${window.utils.escapeHtml(p.area)}, ${window.utils.escapeHtml(p.city)}</span>
                </div>
                <div class="price-tag" style="margin-top:4px">${window.utils.formatCurrency(p.dailyRent)} <span>/ day</span></div>
                <div style="display:flex;gap:8px;margin-top:12px;flex-wrap:wrap">
                  <a href="list-item.html?id=${p.productId}" class="btn btn-outline btn-sm">Edit</a>
                  <button type="button" class="btn btn-mint btn-sm" onclick="window.toggleListingStatus(${p.productId}, '${toggleTarget}')">${toggleLabel}</button>
                  <button type="button" class="btn btn-secondary btn-sm" onclick="window.deleteListing(${p.productId})">Delete</button>
                </div>
              </div>
            </article>
          `;
        }).join('');
      }
      window.utils.renderIcons();
    } catch (err) {
      grid.innerHTML = `<div class="alert alert-error" style="grid-column:1/-1">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  document.querySelectorAll('#listings-tabs .tab-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#listings-tabs .tab-btn').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      currentStatus = btn.dataset.status;
      loadListings();
    });
  });

  window.toggleListingStatus = async (productId, status) => {
    try {
      await window.api.patch(`/products/${productId}/status`, { status });
      window.utils.showToast('Listing status updated to ' + status);
      loadListings();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  window.deleteListing = async (productId) => {
    if (!confirm('Are you sure you want to delete this listing?')) return;
    try {
      await window.api.delete('/products/' + productId);
      window.utils.showToast('Listing removed');
      loadListings();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  await loadListings();
});
