document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  localStorage.setItem('bb_active_role', 'OWNER');
  await window.navbar.render('my-listings');

  let currentStatus = 'ACTIVE';
  const grid = document.getElementById('my-listings-grid');
  const availModal = document.getElementById('avail-modal');
  const availBody = document.getElementById('avail-modal-body');

  document.getElementById('close-avail-modal').addEventListener('click', () => availModal.classList.remove('open'));
  availModal.addEventListener('click', (e) => { if (e.target === availModal) availModal.classList.remove('open'); });

  async function loadListings() {
    grid.innerHTML = window.utils.renderProductSkeletons(4);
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
          const imgUrl = p.images && p.images.length
            ? window.api.resolveAssetUrl(p.images[0].imageUrl)
            : window.utils.getProductFallbackImage(p);
          const toggleTarget = p.status === 'ACTIVE' ? 'PAUSED' : 'ACTIVE';
          const toggleLabel = p.status === 'ACTIVE' ? 'Pause' : 'Activate';
          const isWeekly = p.pricingPeriod === 'WEEK' && p.weeklyRent;
          const priceVal = isWeekly ? p.weeklyRent : p.dailyRent;
          const priceUnit = isWeekly ? '/ week' : '/ day';

          return `
            <article class="product-card">
              <div class="product-card-media">
                <a href="product-details.html?id=${p.productId}">
                  <img src="${window.utils.escapeHtml(imgUrl)}" alt="${window.utils.escapeHtml(p.title)}">
                </a>
                <span class="condition-chip">${window.utils.escapeHtml(p.status)}${p.approvalStatus && p.approvalStatus !== 'APPROVED' ? ' • ' + p.approvalStatus : ''}</span>
              </div>
              <div class="product-card-body">
                <h3 class="product-card-title">${window.utils.escapeHtml(p.title)}</h3>
                <div class="product-card-loc">
                  <i data-lucide="map-pin" style="width:14px;height:14px;color:var(--accent)"></i>
                  <span>${window.utils.escapeHtml(p.area)}, ${window.utils.escapeHtml(p.city)}</span>
                </div>
                <div class="price-tag" style="margin-top:4px">${window.utils.formatCurrency(priceVal)} <span>${priceUnit}</span></div>
                <div style="display:flex;gap:8px;margin-top:12px;flex-wrap:wrap">
                  <a href="list-item.html?id=${p.productId}" class="btn btn-outline btn-sm">Edit</a>
                  <button type="button" class="btn btn-outline btn-sm" onclick="window.openAvailabilityModal(${p.productId}, '${window.utils.escapeHtml(p.title).replace(/'/g, '&#39;')}')">Dates</button>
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

  window.openAvailabilityModal = async (productId, title) => {
    document.getElementById('avail-modal-title').textContent = `Availability • ${title}`;
    availBody.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    availModal.classList.add('open');

    try {
      const ov = await window.api.get(`/products/${productId}/availability`);
      let ranges = (ov && ov.ownerWindows) ? ov.ownerWindows.map((w) => ({
        startDate: w.startDate,
        endDate: w.endDate,
        available: w.available
      })) : [];

      function renderAvailEditor() {
        availBody.innerHTML = `
          <p class="page-subtitle" style="margin-bottom:12px">Add open availability windows or block specific dates.</p>
          <div id="avail-ranges-list" style="margin-bottom:14px">
            ${ranges.length ? ranges.map((r, idx) => `
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;padding:8px 10px;border:1px solid var(--border);border-radius:10px;margin-bottom:8px">
                <div>
                  <strong>${r.startDate} → ${r.endDate}</strong>
                  <span class="badge ${r.available ? 'badge-mint' : 'badge-dark'}" style="margin-left:6px">${r.available ? 'Open' : 'Blocked'}</span>
                </div>
                <button type="button" class="btn btn-secondary btn-sm" data-rm-idx="${idx}">Remove</button>
              </div>
            `).join('') : '<div class="alert">No custom windows set (defaults to available except booked dates).</div>'}
          </div>
          <form id="add-avail-range-form" class="card-muted" style="margin-bottom:14px">
            <div class="grid-2" style="gap:10px">
              <div class="form-group" style="margin-bottom:8px">
                <label class="form-label" for="av-start">Start Date</label>
                <input class="form-control" id="av-start" type="date" required>
              </div>
              <div class="form-group" style="margin-bottom:8px">
                <label class="form-label" for="av-end">End Date</label>
                <input class="form-control" id="av-end" type="date" required>
              </div>
            </div>
            <div style="display:flex;gap:10px;align-items:center;flex-wrap:wrap">
              <select class="form-select" id="av-type" style="width:auto">
                <option value="true">Open Window</option>
                <option value="false">Blocked Dates</option>
              </select>
              <button type="submit" class="btn btn-mint btn-sm">Add Range</button>
            </div>
          </form>
          <button type="button" class="btn btn-primary btn-block" id="save-avail-btn">Save Availability</button>
        `;

        availBody.querySelectorAll('[data-rm-idx]').forEach((btn) => {
          btn.addEventListener('click', () => {
            ranges.splice(Number(btn.dataset.rmIdx), 1);
            renderAvailEditor();
          });
        });

        availBody.querySelector('#add-avail-range-form').addEventListener('submit', (e) => {
          e.preventDefault();
          const s = document.getElementById('av-start').value;
          const en = document.getElementById('av-end').value;
          if (!s || !en || en < s) {
            window.utils.showToast('End date cannot be before start date', 'error');
            return;
          }
          ranges.push({
            startDate: s,
            endDate: en,
            available: document.getElementById('av-type').value === 'true'
          });
          renderAvailEditor();
        });

        availBody.querySelector('#save-avail-btn').addEventListener('click', async () => {
          const btn = availBody.querySelector('#save-avail-btn');
          btn.disabled = true;
          try {
            await window.api.put(`/products/${productId}/availability`, { ranges });
            availModal.classList.remove('open');
            window.utils.showToast('Availability updated!');
          } catch (err) {
            window.utils.showToast(err.message, 'error');
            btn.disabled = false;
          }
        });
      }

      renderAvailEditor();
    } catch (err) {
      availBody.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  };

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
