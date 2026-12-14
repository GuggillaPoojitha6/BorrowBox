document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAdmin()) return;
  await window.navbar.render('overview', { adminMode: true });

  const modal = document.getElementById('admin-modal');
  document.getElementById('close-admin-modal').addEventListener('click', () => modal.classList.remove('open'));
  modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });

  window.switchAdminTab = function (tabName) {
    document.querySelectorAll('.admin-section').forEach((s) => { s.style.display = 'none'; });
    const target = document.getElementById('admin-tab-' + tabName);
    if (target) target.style.display = 'block';

    if (tabName === 'overview') loadOverview();
    else if (tabName === 'users') loadUsers();
    else if (tabName === 'products') { loadProducts(); loadCategories(); }
    else if (tabName === 'bookings') loadBookings();
    else if (tabName === 'disputes') loadDisputes();
    else if (tabName === 'reports') loadReports();
  };

  async function loadOverview() {
    const grid = document.getElementById('admin-stats-grid');
    try {
      const d = await window.api.get('/admin/dashboard');
      const cards = [
        { label: 'Total Users', value: d.totalUsers, icon: 'users' },
        { label: 'Total Products', value: d.totalProducts, icon: 'boxes' },
        { label: 'Active Products', value: d.activeProducts, icon: 'check-circle' },
        { label: 'Total Bookings', value: d.totalBookings, icon: 'calendar' },
        { label: 'Pending Requests', value: d.pendingRequests, icon: 'clock' },
        { label: 'Completed Bookings', value: d.completedBookings, icon: 'award' },
        { label: 'Open Disputes', value: d.openDisputes, icon: 'shield-alert' }
      ];
      grid.innerHTML = cards.map((c) => `
        <div class="stat-card">
          <div>
            <div class="stat-value">${c.value}</div>
            <div class="stat-label">${c.label}</div>
          </div>
          <div class="stat-icon"><i data-lucide="${c.icon}" style="width:22px;height:22px"></i></div>
        </div>
      `).join('');
      window.utils.renderIcons();
    } catch (err) {
      grid.innerHTML = `<div class="alert alert-error" style="grid-column:1/-1">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  async function loadUsers() {
    const q = document.getElementById('admin-user-search').value.trim();
    const status = document.getElementById('admin-user-status').value;
    const qs = new URLSearchParams({ size: '40' });
    if (q) qs.set('q', q);
    if (status) qs.set('status', status);

    const wrap = document.getElementById('admin-users-table');
    try {
      const res = await window.api.get('/admin/users?' + qs.toString());
      const items = (res && res.items) || [];
      wrap.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Email</th><th>City</th><th>Roles</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              ${items.map((u) => {
                const nextStatus = u.accountStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
                const btnLabel = u.accountStatus === 'ACTIVE' ? 'Suspend' : 'Activate';
                return `
                  <tr>
                    <td><strong>${window.utils.escapeHtml(u.fullName)}</strong></td>
                    <td>${window.utils.escapeHtml(u.email)}</td>
                    <td>${window.utils.escapeHtml(u.city || '—')}</td>
                    <td>${(u.roles || []).join(', ')}</td>
                    <td>${window.utils.statusBadge(u.accountStatus)}</td>
                    <td>
                      <button type="button" class="btn btn-outline btn-sm" onclick="window.adminToggleUser(${u.userId}, '${nextStatus}')">${btnLabel}</button>
                    </td>
                  </tr>
                `;
              }).join('')}
            </tbody>
          </table>
        </div>
      `;
    } catch (err) {
      wrap.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  window.adminToggleUser = async (userId, accountStatus) => {
    try {
      await window.api.patch(`/admin/users/${userId}/status`, { accountStatus });
      window.utils.showToast('User status updated to ' + accountStatus);
      loadUsers();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  async function loadProducts() {
    const q = document.getElementById('admin-prod-search').value.trim();
    const status = document.getElementById('admin-prod-status').value;
    const qs = new URLSearchParams({ size: '40' });
    if (q) qs.set('q', q);
    if (status) qs.set('status', status);
    const wrap = document.getElementById('admin-products-table');
    try {
      const res = await window.api.get('/admin/products?' + qs.toString());
      const items = (res && res.items) || [];
      wrap.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead><tr><th>Title</th><th>Category</th><th>Owner</th><th>City</th><th>Rent/day</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              ${items.map((p) => `
                <tr>
                  <td><a href="product-details.html?id=${p.productId}" style="color:var(--accent);font-weight:600">${window.utils.escapeHtml(p.title)}</a></td>
                  <td>${window.utils.escapeHtml(p.category.categoryName)}</td>
                  <td>${window.utils.escapeHtml(p.owner.fullName)}</td>
                  <td>${window.utils.escapeHtml(p.city)}</td>
                  <td>${window.utils.formatCurrency(p.dailyRent)}</td>
                  <td>${window.utils.statusBadge(p.status)}</td>
                  <td><button type="button" class="btn btn-secondary btn-sm" onclick="window.adminRemoveProduct(${p.productId})">Remove</button></td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
    } catch (err) {
      wrap.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  window.adminRemoveProduct = async (productId) => {
    if (!confirm('Remove this listing from the marketplace?')) return;
    try {
      await window.api.delete('/admin/products/' + productId);
      window.utils.showToast('Listing removed');
      loadProducts();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  async function loadCategories() {
    const listEl = document.getElementById('admin-categories-list');
    try {
      const cats = await window.api.get('/categories');
      listEl.innerHTML = `
        <div style="display:flex;flex-wrap:wrap;gap:10px">
          ${cats.map((c) => `
            <div class="badge badge-outline" style="padding:8px 14px;gap:8px">
              <strong>${window.utils.escapeHtml(c.categoryName)}</strong>
              <button type="button" style="border:none;background:transparent;cursor:pointer;color:var(--text-secondary)" onclick="window.adminDeleteCat(${c.categoryId})" title="Delete">×</button>
            </div>
          `).join('')}
        </div>
      `;
    } catch {
      listEl.innerHTML = '';
    }
  }

  document.getElementById('admin-cat-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await window.api.post('/admin/categories', {
        categoryName: document.getElementById('new-cat-name').value.trim(),
        description: document.getElementById('new-cat-desc').value.trim(),
        icon: document.getElementById('new-cat-icon').value.trim() || 'box'
      });
      document.getElementById('admin-cat-form').reset();
      window.utils.showToast('Category added');
      loadCategories();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  });

  window.adminDeleteCat = async (id) => {
    if (!confirm('Delete this category?')) return;
    try {
      await window.api.delete('/admin/categories/' + id);
      window.utils.showToast('Category deleted');
      loadCategories();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  async function loadBookings() {
    const q = document.getElementById('admin-book-search').value.trim();
    const status = document.getElementById('admin-book-status').value;
    const qs = new URLSearchParams({ size: '40' });
    if (q) qs.set('q', q);
    if (status) qs.set('status', status);
    const wrap = document.getElementById('admin-bookings-table');
    try {
      const res = await window.api.get('/admin/bookings?' + qs.toString());
      const items = (res && res.items) || [];
      wrap.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead><tr><th>ID</th><th>Product</th><th>Owner</th><th>Borrower</th><th>Dates</th><th>Est. Rent</th><th>Status</th></tr></thead>
            <tbody>
              ${items.map((b) => `
                <tr>
                  <td>#${b.bookingId}</td>
                  <td><strong>${window.utils.escapeHtml(b.productTitle)}</strong></td>
                  <td>${window.utils.escapeHtml(b.owner.fullName)}</td>
                  <td>${window.utils.escapeHtml(b.borrower.fullName)}</td>
                  <td>${b.startDate} → ${b.endDate}</td>
                  <td>${window.utils.formatCurrency(b.totalRent)}</td>
                  <td>${window.utils.statusBadge(b.bookingStatus)}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
    } catch (err) {
      wrap.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  async function loadDisputes() {
    const status = document.getElementById('admin-disp-status').value;
    const qs = status ? `?status=${status}&size=40` : '?size=40';
    const listEl = document.getElementById('admin-disputes-list');
    try {
      const res = await window.api.get('/admin/disputes' + qs);
      const items = (res && res.items) || [];
      if (!items.length) {
        listEl.innerHTML = '<div class="empty-state"><h3>No disputes found</h3><p>Nothing to review right now.</p></div>';
        return;
      }
      listEl.innerHTML = items.map((d) => `
        <div class="card" style="margin-bottom:14px">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px">
            <strong>Dispute #${d.disputeId} • Booking #${d.bookingId} (${window.utils.escapeHtml(d.productTitle)})</strong>
            ${window.utils.statusBadge(d.disputeStatus)}
          </div>
          <div style="font-size:0.86rem;color:var(--text-secondary);margin-top:4px">
            Raised by: <strong>${window.utils.escapeHtml(d.raisedByName)}</strong> • Owner: ${window.utils.escapeHtml(d.ownerName)} • Borrower: ${window.utils.escapeHtml(d.borrowerName)}
          </div>
          <div style="font-weight:600;margin-top:8px">${window.utils.escapeHtml(d.reason)}</div>
          <p style="margin:4px 0 12px;font-size:0.9rem">${window.utils.escapeHtml(d.description)}</p>
          ${d.evidenceImage ? `<a href="${window.utils.escapeHtml(window.api.resolveAssetUrl(d.evidenceImage))}" target="_blank" class="btn btn-outline btn-sm" style="margin-bottom:10px">View Evidence</a>` : ''}
          <div style="display:flex;gap:10px;flex-wrap:wrap;align-items:center">
            <select class="form-select" id="disp-stat-${d.disputeId}" style="width:auto">
              <option value="OPEN" ${d.disputeStatus === 'OPEN' ? 'selected' : ''}>OPEN</option>
              <option value="UNDER_REVIEW" ${d.disputeStatus === 'UNDER_REVIEW' ? 'selected' : ''}>UNDER REVIEW</option>
              <option value="RESOLVED" ${d.disputeStatus === 'RESOLVED' ? 'selected' : ''}>RESOLVED</option>
              <option value="DISMISSED" ${d.disputeStatus === 'DISMISSED' ? 'selected' : ''}>DISMISSED</option>
            </select>
            <input class="form-control" id="disp-rem-${d.disputeId}" type="text" value="${window.utils.escapeHtml(d.adminRemarks || '')}" placeholder="Admin remarks..." style="flex:1;min-width:200px">
            <button type="button" class="btn btn-primary btn-sm" onclick="window.adminUpdateDispute(${d.disputeId})">Update</button>
          </div>
        </div>
      `).join('');
    } catch (err) {
      listEl.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  window.adminUpdateDispute = async (disputeId) => {
    try {
      await window.api.patch(`/admin/disputes/${disputeId}`, {
        disputeStatus: document.getElementById('disp-stat-' + disputeId).value,
        adminRemarks: document.getElementById('disp-rem-' + disputeId).value.trim()
      });
      window.utils.showToast('Dispute updated');
      loadDisputes();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  async function loadReports() {
    const grid = document.getElementById('admin-reports-grid');
    try {
      const r = await window.api.get('/admin/reports');
      const renderMapCard = (title, map) => `
        <div class="card">
          <h3 style="margin:0 0 12px">${title}</h3>
          ${Object.entries(map || {}).map(([k, v]) => `
            <div class="summary-row"><span>${window.utils.escapeHtml(k)}</span><strong>${v}</strong></div>
          `).join('')}
        </div>
      `;
      grid.innerHTML =
        renderMapCard('User Statistics', r.userStats) +
        renderMapCard('Product Statistics', r.productStats) +
        renderMapCard('Booking Statistics', r.bookingStats) +
        renderMapCard('Category Breakdown', r.categoryStats);
    } catch (err) {
      grid.innerHTML = `<div class="alert alert-error" style="grid-column:1/-1">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  ['admin-user-search', 'admin-user-status'].forEach((id) =>
    document.getElementById(id).addEventListener('change', loadUsers));
  ['admin-prod-search', 'admin-prod-status'].forEach((id) =>
    document.getElementById(id).addEventListener('change', loadProducts));
  ['admin-book-search', 'admin-book-status'].forEach((id) =>
    document.getElementById(id).addEventListener('change', loadBookings));
  document.getElementById('admin-disp-status').addEventListener('change', loadDisputes);

  await loadOverview();
});
