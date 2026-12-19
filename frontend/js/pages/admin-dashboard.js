document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAdmin()) return;
  await window.navbar.render('overview', { adminMode: true });

  const shell = document.getElementById('admin-shell');
  const sidebarToggle = document.getElementById('admin-sidebar-toggle');
  const mobileClose = document.getElementById('admin-mobile-close');
  const overlay = document.getElementById('admin-overlay');
  const topbarTitle = document.getElementById('admin-topbar-title');

  const tabTitles = {
    overview: 'Dashboard',
    users: 'Users',
    products: 'Listings',
    categories: 'Categories',
    bookings: 'Bookings',
    disputes: 'Disputes',
    reviews: 'Reviews',
    reports: 'Reports',
    settings: 'Settings'
  };
  let currentTab = 'overview';

  if (sidebarToggle) {
    sidebarToggle.addEventListener('click', () => {
      if (window.innerWidth <= 960) {
        shell.classList.toggle('mobile-open');
      } else {
        shell.classList.toggle('sidebar-collapsed');
      }
    });
  }
  if (mobileClose) mobileClose.addEventListener('click', () => shell.classList.remove('mobile-open'));
  if (overlay) overlay.addEventListener('click', () => shell.classList.remove('mobile-open'));

  document.getElementById('admin-sidebar-logout').addEventListener('click', () => window.auth.logout(true));

  const modal = document.getElementById('admin-modal');
  const modalTitle = document.getElementById('admin-modal-title');
  const modalBody = document.getElementById('admin-modal-body');

  document.getElementById('close-admin-modal').addEventListener('click', () => modal.classList.remove('open'));
  modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });

  window.switchAdminTab = function (tabName) {
    currentTab = tabName;
    document.querySelectorAll('.admin-section').forEach((s) => { s.style.display = 'none'; });
    const target = document.getElementById('admin-tab-' + tabName);
    if (target) target.style.display = 'block';
    if (topbarTitle) topbarTitle.textContent = tabTitles[tabName] || 'Dashboard';

    document.querySelectorAll('[data-admin-tab]').forEach((b) => {
      b.classList.toggle('active', b.getAttribute('data-admin-tab') === tabName);
    });
    shell.classList.remove('mobile-open');

    if (tabName === 'overview') loadOverview();
    else if (tabName === 'users') loadUsers();
    else if (tabName === 'products') loadProducts();
    else if (tabName === 'categories') loadCategories();
    else if (tabName === 'bookings') loadBookings();
    else if (tabName === 'disputes') loadDisputes();
    else if (tabName === 'reviews') loadReviewSelectors();
    else if (tabName === 'reports') loadReportsAndFinance();
    else if (tabName === 'settings') loadSettingsAndAudit();
  };

  document.querySelectorAll('[data-admin-tab]').forEach((btn) => {
    btn.addEventListener('click', () => window.switchAdminTab(btn.getAttribute('data-admin-tab')));
  });

  async function loadOverview() {
    const grid = document.getElementById('admin-stats-grid');
    grid.innerHTML = window.utils.renderStatSkeletons(8);
    try {
      const d = await window.api.get('/admin/dashboard');
      const cards = [
        { label: 'Total Users', value: d.totalUsers ?? 0, icon: 'users' },
        { label: 'Total Listings', value: d.totalProducts ?? 0, icon: 'boxes' },
        { label: 'Active Listings', value: d.activeProducts ?? 0, icon: 'check-circle' },
        { label: 'Pending Approvals', value: d.pendingApprovals ?? 0, icon: 'shield' },
        { label: 'Total Bookings', value: d.totalBookings ?? 0, icon: 'calendar' },
        { label: 'Pending Requests', value: d.pendingRequests ?? 0, icon: 'clock' },
        { label: 'Active Rentals', value: d.activeRentals ?? 0, icon: 'play-circle' },
        { label: 'Completed Bookings', value: d.completedBookings ?? 0, icon: 'award' },
        { label: 'Open Disputes', value: d.openDisputes ?? 0, icon: 'shield-alert' },
        { label: 'Confirmed Manual Volume', value: window.utils.formatCurrency(d.totalRentalVolume || 0), icon: 'indian-rupee' },
        { label: 'Deposits Recorded Held', value: window.utils.formatCurrency(d.totalDepositsHeld || 0), icon: 'lock' }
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
    wrap.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    try {
      const res = await window.api.get('/admin/users?' + qs.toString());
      const items = (res && res.items) || [];
      if (!items.length) {
        wrap.innerHTML = '<div class="empty-state"><h3>No users match your filter</h3></div>';
        return;
      }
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
    wrap.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    try {
      const res = await window.api.get('/admin/products?' + qs.toString());
      const items = (res && res.items) || [];
      if (!items.length) {
        wrap.innerHTML = '<div class="empty-state"><h3>No listings match your filter</h3></div>';
        return;
      }
      wrap.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead><tr><th>Title</th><th>Category</th><th>Owner</th><th>City</th><th>Rent/day</th><th>Status</th><th>Approval</th><th>Actions</th></tr></thead>
            <tbody>
              ${items.map((p) => `
                <tr>
                  <td><a href="product-details.html?id=${p.productId}" target="_blank" style="color:var(--accent-dark);font-weight:600">${window.utils.escapeHtml(p.title)}</a></td>
                  <td>${window.utils.escapeHtml(p.category.categoryName)}</td>
                  <td>${window.utils.escapeHtml(p.owner.fullName)}</td>
                  <td>${window.utils.escapeHtml(p.city)}</td>
                  <td>${window.utils.formatCurrency(p.dailyRent)}</td>
                  <td>${window.utils.statusBadge(p.status)}</td>
                  <td>
                    <select class="form-select" style="width:auto;padding:4px 8px;font-size:0.8rem" onchange="window.adminSetApproval(${p.productId}, this.value)">
                      <option value="APPROVED" ${p.approvalStatus === 'APPROVED' ? 'selected' : ''}>APPROVED</option>
                      <option value="PENDING" ${p.approvalStatus === 'PENDING' ? 'selected' : ''}>PENDING</option>
                      <option value="REJECTED" ${p.approvalStatus === 'REJECTED' ? 'selected' : ''}>REJECTED</option>
                    </select>
                  </td>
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

  window.adminSetApproval = async (productId, approvalStatus) => {
    try {
      await window.api.patch(`/admin/products/${productId}/approval`, { approvalStatus });
      window.utils.showToast('Listing approval updated to ' + approvalStatus);
      loadProducts();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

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

  let categoriesCache = [];
  async function loadCategories() {
    const listEl = document.getElementById('admin-categories-list');
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    try {
      const cats = window.utils.sortCategoriesByPriority(await window.api.get('/categories'));
      categoriesCache = cats;
      listEl.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead><tr><th>Category</th><th>Description</th><th>Icon</th><th>Actions</th></tr></thead>
            <tbody>
              ${cats.map((c) => `
                <tr>
                  <td>
                    <div style="display:flex;align-items:center;gap:10px">
                      <img src="${window.utils.escapeHtml(window.utils.getCategoryImage(c))}" alt="" style="width:32px;height:32px;border-radius:8px;object-fit:cover">
                      <strong>${window.utils.escapeHtml(c.categoryName)}</strong>
                    </div>
                  </td>
                  <td style="color:var(--text-secondary)">${window.utils.escapeHtml(c.description || '—')}</td>
                  <td><code>${window.utils.escapeHtml(c.icon || 'box')}</code></td>
                  <td style="display:flex;gap:8px">
                    <button type="button" class="btn btn-outline btn-sm" onclick="window.adminEditCat(${c.categoryId})">Edit</button>
                    <button type="button" class="btn btn-secondary btn-sm" onclick="window.adminDeleteCat(${c.categoryId})">Delete</button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
      window.utils.renderIcons();
    } catch (err) {
      listEl.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  window.adminEditCat = (catId) => {
    const c = categoriesCache.find((item) => item.categoryId === catId);
    if (!c) return;
    modalTitle.textContent = `Edit Category: ${c.categoryName}`;
    modalBody.innerHTML = `
      <form id="edit-cat-form">
        <div class="form-group">
          <label class="form-label" for="edit-cat-name">Category Name</label>
          <input class="form-control" id="edit-cat-name" type="text" required value="${window.utils.escapeHtml(c.categoryName)}">
        </div>
        <div class="form-group">
          <label class="form-label" for="edit-cat-desc">Description</label>
          <input class="form-control" id="edit-cat-desc" type="text" value="${window.utils.escapeHtml(c.description || '')}">
        </div>
        <div class="form-group">
          <label class="form-label" for="edit-cat-icon">Lucide Icon</label>
          <input class="form-control" id="edit-cat-icon" type="text" value="${window.utils.escapeHtml(c.icon || 'box')}">
        </div>
        <button type="submit" class="btn btn-primary btn-block">Save Category</button>
      </form>
    `;
    modal.classList.add('open');
    document.getElementById('edit-cat-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await window.api.put('/admin/categories/' + catId, {
          categoryName: document.getElementById('edit-cat-name').value.trim(),
          description: document.getElementById('edit-cat-desc').value.trim(),
          icon: document.getElementById('edit-cat-icon').value.trim() || 'box',
          active: true
        });
        modal.classList.remove('open');
        window.utils.showToast('Category updated');
        loadCategories();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
      }
    });
  };

  document.getElementById('admin-cat-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await window.api.post('/admin/categories', {
        categoryName: document.getElementById('new-cat-name').value.trim(),
        description: document.getElementById('new-cat-desc').value.trim(),
        icon: document.getElementById('new-cat-icon').value.trim() || 'box'
      });
      document.getElementById('admin-cat-form').reset();
      document.getElementById('new-cat-icon').value = 'wrench';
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
    wrap.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    try {
      const res = await window.api.get('/admin/bookings?' + qs.toString());
      const items = (res && res.items) || [];
      if (!items.length) {
        wrap.innerHTML = '<div class="empty-state"><h3>No bookings match your filter</h3></div>';
        return;
      }
      wrap.innerHTML = `
        <div class="table-wrap">
          <table>
            <thead><tr><th>ID</th><th>Product</th><th>Owner</th><th>Borrower</th><th>Dates</th><th>Rent</th><th>Exchange</th><th>Status</th><th></th></tr></thead>
            <tbody>
              ${items.map((b) => `
                <tr>
                  <td>#${b.bookingId}</td>
                  <td><strong>${window.utils.escapeHtml(b.productTitle)}</strong></td>
                  <td>${window.utils.escapeHtml(b.owner.fullName)}</td>
                  <td>${window.utils.escapeHtml(b.borrower.fullName)}</td>
                  <td>${b.startDate} → ${b.endDate}</td>
                  <td>${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</td>
                  <td>${b.payment ? window.utils.statusBadge(b.payment.paymentStatus) : '—'}</td>
                  <td>${window.utils.statusBadge(b.bookingStatus)}</td>
                  <td><button type="button" class="btn btn-outline btn-sm" onclick="window.adminViewBooking(${b.bookingId})">Inspect</button></td>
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

  window.adminViewBooking = async (bookingId) => {
    modalTitle.textContent = `Booking #${bookingId}`;
    modalBody.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    modal.classList.add('open');
    try {
      const b = await window.api.get(`/admin/bookings/${bookingId}`);
      modalBody.innerHTML = `
        <div class="summary-row"><span>Product</span><strong>${window.utils.escapeHtml(b.productTitle)}</strong></div>
        <div class="summary-row"><span>Status</span>${window.utils.statusBadge(b.bookingStatus)}</div>
        <div class="summary-row"><span>Owner</span><strong>${window.utils.escapeHtml(b.owner.fullName)}</strong></div>
        <div class="summary-row"><span>Borrower</span><strong>${window.utils.escapeHtml(b.borrower.fullName)}</strong></div>
        <div class="summary-row"><span>Dates</span><strong>${b.startDate} → ${b.endDate} (${b.rentalDays}d)</strong></div>
        <div class="summary-row"><span>Rental Amount</span><strong>${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong></div>
        <div class="summary-row"><span>Deposit</span><strong>${window.utils.formatCurrency(b.securityDeposit || 0)}</strong></div>
        ${b.payment ? `<div class="summary-row"><span>Manual Exchange</span>${window.utils.statusBadge(b.payment.paymentStatus)}</div>` : ''}
        ${b.deposit ? `<div class="summary-row"><span>Deposit Ledger</span>${window.utils.statusBadge(b.deposit.refundStatus)}</div>` : ''}
        ${b.pickupReport ? `<div class="card-muted" style="margin-top:10px"><strong>Pickup Report</strong><div style="font-size:0.84rem">${window.utils.escapeHtml(b.pickupReport.conditionNotes)}</div></div>` : ''}
        ${b.returnReport ? `<div class="card-muted" style="margin-top:10px"><strong>Return Report</strong><div style="font-size:0.84rem">${window.utils.escapeHtml(b.returnReport.conditionNotes)}</div></div>` : ''}
      `;
    } catch (err) {
      modalBody.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  };

  async function loadDisputes() {
    const status = document.getElementById('admin-disp-status').value;
    const qs = status ? `?status=${status}&size=40` : '?size=40';
    const listEl = document.getElementById('admin-disputes-list');
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    try {
      const res = await window.api.get('/admin/disputes' + qs);
      const items = (res && res.items) || [];
      if (!items.length) {
        listEl.innerHTML = '<div class="empty-state"><h3>No disputes found</h3><p>Nothing to review right now.</p></div>';
        return;
      }
      listEl.innerHTML = items.map((d) => {
        const evList = Array.isArray(d.evidenceList) ? d.evidenceList : [];
        return `
          <div class="card" style="margin-bottom:14px">
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px">
              <strong>Dispute #${d.disputeId} &bull; Booking #${d.bookingId} (${window.utils.escapeHtml(d.productTitle)})</strong>
              ${window.utils.statusBadge(d.disputeStatus)}
            </div>
            <div style="font-size:0.86rem;color:var(--text-secondary);margin-top:4px">
              Raised by: <strong>${window.utils.escapeHtml(d.raisedByName)}</strong> &bull; Owner: ${window.utils.escapeHtml(d.ownerName)} &bull; Borrower: ${window.utils.escapeHtml(d.borrowerName)}
            </div>
            <div style="font-weight:600;margin-top:8px">${window.utils.escapeHtml(d.reason)}</div>
            <p style="margin:4px 0 10px;font-size:0.9rem">${window.utils.escapeHtml(d.description)}</p>
            <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:12px">
              ${d.evidenceImage ? `<a href="${window.utils.escapeHtml(window.api.resolveAssetUrl(d.evidenceImage))}" target="_blank" class="btn btn-outline btn-sm">Primary Evidence</a>` : ''}
              ${evList.map((ev, i) => `
                <a href="${window.utils.escapeHtml(window.api.resolveAssetUrl(ev.fileUrl))}" target="_blank" class="btn btn-outline btn-sm">
                  Evidence #${i + 1}${ev.caption ? ' (' + window.utils.escapeHtml(ev.caption) + ')' : ''}
                </a>
              `).join('')}
            </div>
            <div class="grid-2" style="gap:10px;margin-bottom:10px">
              <select class="form-select" id="disp-stat-${d.disputeId}">
                <option value="OPEN" ${d.disputeStatus === 'OPEN' ? 'selected' : ''}>OPEN</option>
                <option value="UNDER_REVIEW" ${d.disputeStatus === 'UNDER_REVIEW' ? 'selected' : ''}>UNDER REVIEW</option>
                <option value="RESOLVED" ${d.disputeStatus === 'RESOLVED' ? 'selected' : ''}>RESOLVED</option>
                <option value="DISMISSED" ${d.disputeStatus === 'DISMISSED' ? 'selected' : ''}>DISMISSED</option>
              </select>
              <input class="form-control" id="disp-adj-${d.disputeId}" type="number" min="0" step="0.01" value="${d.refundAdjustment != null ? d.refundAdjustment : ''}" placeholder="Deposit adjustment note ₹ (manual ledger)">
            </div>
            <div style="display:flex;gap:10px;flex-wrap:wrap;align-items:center">
              <input class="form-control" id="disp-rem-${d.disputeId}" type="text" value="${window.utils.escapeHtml(d.adminRemarks || '')}" placeholder="Admin remarks..." style="flex:1;min-width:180px">
              <input class="form-control" id="disp-res-${d.disputeId}" type="text" value="${window.utils.escapeHtml(d.resolutionNotes || '')}" placeholder="Resolution notes..." style="flex:1;min-width:180px">
              <button type="button" class="btn btn-primary btn-sm" onclick="window.adminUpdateDispute(${d.disputeId})">Update</button>
            </div>
          </div>
        `;
      }).join('');
    } catch (err) {
      listEl.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  window.adminUpdateDispute = async (disputeId) => {
    const adjRaw = document.getElementById('disp-adj-' + disputeId).value;
    try {
      await window.api.patch(`/admin/disputes/${disputeId}`, {
        disputeStatus: document.getElementById('disp-stat-' + disputeId).value,
        adminRemarks: document.getElementById('disp-rem-' + disputeId).value.trim() || null,
        resolutionNotes: document.getElementById('disp-res-' + disputeId).value.trim() || null,
        refundAdjustment: adjRaw !== '' ? Number(adjRaw) : null
      });
      window.utils.showToast('Dispute updated (manual ledger record)');
      loadDisputes();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  async function loadReviewSelectors() {
    const prodSelect = document.getElementById('admin-review-product-select');
    const userSelect = document.getElementById('admin-review-user-select');
    const allOut = document.getElementById('admin-all-reviews-out');
    if (allOut) allOut.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    try {
      const [prodsRes, usersRes, allRes] = await Promise.all([
        window.api.get('/admin/products?size=40'),
        window.api.get('/admin/users?size=40'),
        window.api.get('/admin/reviews?size=25').catch(() => ({ items: [] }))
      ]);
      const prods = (prodsRes && prodsRes.items) || [];
      const users = (usersRes && usersRes.items) || [];
      const allReviews = (allRes && allRes.items) || [];

      prodSelect.innerHTML = '<option value="">Select a listing...</option>' + prods.map((p) =>
        `<option value="${p.productId}">#${p.productId} — ${window.utils.escapeHtml(p.title)}</option>`
      ).join('');

      userSelect.innerHTML = '<option value="">Select a member...</option>' + users.map((u) =>
        `<option value="${u.userId}">${window.utils.escapeHtml(u.fullName)} (${window.utils.escapeHtml(u.email)})</option>`
      ).join('');

      if (allOut) {
        allOut.innerHTML = allReviews.length
          ? `<div class="table-wrap"><table><thead><tr><th>ID</th><th>Booking</th><th>Product</th><th>Reviewer &rarr; Reviewed</th><th>Rating</th><th>Comment</th><th>Action</th></tr></thead><tbody>
              ${allReviews.map((r) => `
                <tr>
                  <td>#${r.reviewId}</td>
                  <td>#${r.bookingId}</td>
                  <td>${window.utils.escapeHtml(r.productTitle || '')}</td>
                  <td>${window.utils.escapeHtml(r.reviewerName)} &rarr; ${window.utils.escapeHtml(r.reviewedUserName)}</td>
                  <td><span class="badge badge-mint">${'★'.repeat(r.rating)} (${r.rating}/5)</span></td>
                  <td>${window.utils.escapeHtml(r.comment || '—')}</td>
                  <td><button type="button" class="btn btn-secondary btn-sm" onclick="window.adminDeleteReview(${r.reviewId})">Remove</button></td>
                </tr>
              `).join('')}
            </tbody></table></div>`
          : '<p style="color:var(--text-secondary);margin:0">No reviews recorded across the platform yet.</p>';
      }
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  }

  window.adminDeleteReview = async (reviewId) => {
    try {
      await window.api.delete(`/admin/reviews/${reviewId}`);
      window.utils.showToast('Review removed');
      loadReviewSelectors();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  document.getElementById('load-prod-reviews-btn').addEventListener('click', async () => {
    const pid = document.getElementById('admin-review-product-select').value;
    const out = document.getElementById('admin-prod-reviews-out');
    if (!pid) return;
    out.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    try {
      const reviews = await window.api.get(`/products/${pid}/reviews`);
      out.innerHTML = (reviews && reviews.length)
        ? reviews.map((r) => `
            <div style="padding:10px 0;border-bottom:1px solid var(--border);font-size:0.88rem">
              <div style="display:flex;justify-content:space-between;align-items:center">
                <strong>${window.utils.escapeHtml(r.reviewerName)}</strong>
                <span class="badge badge-mint">${'★'.repeat(r.rating)} (${r.rating}/5)</span>
              </div>
              ${r.comment ? `<p style="margin:5px 0 3px">${window.utils.escapeHtml(r.comment)}</p>` : ''}
              <span style="font-size:0.76rem;color:var(--text-secondary)">${window.utils.formatDate(r.createdAt)}</span>
            </div>
          `).join('')
        : '<div class="empty-state" style="padding:28px"><p style="margin:0">No reviews recorded for this listing yet.</p></div>';
    } catch (err) {
      out.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  });

  document.getElementById('load-user-reviews-btn').addEventListener('click', async () => {
    const uid = document.getElementById('admin-review-user-select').value;
    const out = document.getElementById('admin-user-reviews-out');
    if (!uid) return;
    out.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';
    try {
      const data = await window.api.get(`/users/${uid}/reviews`);
      const reviews = (data && data.reviews) || [];
      out.innerHTML = `
        <div class="alert alert-mint" style="margin-bottom:12px">
          Average Rating: <strong>★ ${data.averageRating || 0}</strong> (${data.totalReviews || 0} total)
        </div>
        ${reviews.length ? reviews.map((r) => `
          <div style="padding:10px 0;border-bottom:1px solid var(--border);font-size:0.88rem">
            <div style="display:flex;justify-content:space-between;align-items:center">
              <strong>${window.utils.escapeHtml(r.reviewerName)}</strong>
              <span class="badge badge-mint">${'★'.repeat(r.rating)} (${r.rating}/5)</span>
            </div>
            <div style="font-size:0.78rem;color:var(--text-secondary)">Item: ${window.utils.escapeHtml(r.productTitle)}</div>
            ${r.comment ? `<p style="margin:4px 0 2px">${window.utils.escapeHtml(r.comment)}</p>` : ''}
          </div>
        `).join('') : '<div class="empty-state" style="padding:28px"><p style="margin:0">No reviews for this member yet.</p></div>'}
      `;
    } catch (err) {
      out.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  });

  async function loadReportsAndFinance() {
    const finWrap = document.getElementById('admin-finance-wrap');
    const grid = document.getElementById('admin-reports-grid');
    finWrap.innerHTML = window.utils.renderStatSkeletons(3);
    grid.innerHTML = '<div class="spinner-wrap" style="grid-column:1/-1"><div class="spinner"></div></div>';
    try {
      const [fin, r] = await Promise.all([
        window.api.get('/admin/finance'),
        window.api.get('/admin/reports')
      ]);

      finWrap.innerHTML = `
        <div class="grid-3" style="margin-bottom:20px">
          <div class="stat-card"><div><div class="stat-value">${window.utils.formatCurrency(fin.totalRentalVolume || 0)}</div><div class="stat-label">Confirmed Manual Rental Volume</div></div><div class="stat-icon"><i data-lucide="indian-rupee" style="width:20px;height:20px"></i></div></div>
          <div class="stat-card"><div><div class="stat-value">${window.utils.formatCurrency(fin.depositsHeld || 0)}</div><div class="stat-label">Deposits Recorded Held</div></div><div class="stat-icon"><i data-lucide="lock" style="width:20px;height:20px"></i></div></div>
          <div class="stat-card"><div><div class="stat-value">${window.utils.formatCurrency(fin.depositsRefunded || 0)}</div><div class="stat-label">Deposits Settled / Refunded</div></div><div class="stat-icon"><i data-lucide="check-circle" style="width:20px;height:20px"></i></div></div>
        </div>
        <div class="grid-2">
          <div class="card">
            <h3 style="margin:0 0 10px">Recent Manual Exchange Records</h3>
            ${(fin.recentPayments || []).slice(0, 8).map((p) => `
              <div style="padding:8px 0;border-bottom:1px solid var(--border);font-size:0.85rem;display:flex;justify-content:space-between;gap:8px">
                <div><strong>#${p.bookingId}</strong> ${window.utils.escapeHtml(p.itemTitle)}<div style="color:var(--text-secondary)">${window.utils.escapeHtml(p.payerName)} → ${window.utils.escapeHtml(p.payeeName)}</div></div>
                <div style="text-align:right"><strong>${window.utils.formatCurrency(p.totalAmount)}</strong><div>${window.utils.statusBadge(p.paymentStatus)}</div></div>
              </div>
            `).join('') || '<p style="color:var(--text-secondary);margin:0">No records yet.</p>'}
          </div>
          <div class="card">
            <h3 style="margin:0 0 10px">Recent Deposit Ledger Records</h3>
            ${(fin.recentDeposits || []).slice(0, 8).map((d) => `
              <div style="padding:8px 0;border-bottom:1px solid var(--border);font-size:0.85rem;display:flex;justify-content:space-between;gap:8px">
                <div><strong>#${d.bookingId}</strong> ${window.utils.escapeHtml(d.itemTitle)}<div style="color:var(--text-secondary)">${window.utils.escapeHtml(d.borrowerName)}</div></div>
                <div style="text-align:right"><strong>${window.utils.formatCurrency(d.depositAmount)}</strong><div>${window.utils.statusBadge(d.refundStatus)}</div></div>
              </div>
            `).join('') || '<p style="color:var(--text-secondary);margin:0">No deposit records yet.</p>'}
          </div>
        </div>
      `;

      const renderBarCard = (title, map) => {
        const entries = Object.entries(map || {});
        const total = entries.reduce((acc, [, v]) => acc + Number(v || 0), 0);
        const maxVal = Math.max(1, ...entries.map(([, v]) => Number(v || 0)));
        return `
          <div class="card">
            <h3 style="margin:0 0 14px">${title}</h3>
            ${entries.length && total > 0 ? entries.map(([k, v]) => `
              <div class="admin-bar-row">
                <div style="display:flex;justify-content:space-between;font-size:0.86rem">
                  <span>${window.utils.escapeHtml(k)}</span><strong>${v}</strong>
                </div>
                <div class="admin-bar-track">
                  <div class="admin-bar-fill" style="width:${Math.round((Number(v || 0) / maxVal) * 100)}%"></div>
                </div>
              </div>
            `).join('') : '<p style="color:var(--text-secondary);margin:0">No chart data recorded yet.</p>'}
          </div>
        `;
      };

      grid.innerHTML =
        renderBarCard('User Statistics', r.userStats) +
        renderBarCard('Product Statistics', r.productStats) +
        renderBarCard('Booking Statistics', r.bookingStats) +
        renderBarCard('Category Breakdown', r.categoryStats);

      window.utils.renderIcons();
    } catch (err) {
      finWrap.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
      grid.innerHTML = '';
    }
  }

  async function loadSettingsAndAudit() {
    const accEl = document.getElementById('admin-account-summary');
    const apiEl = document.getElementById('admin-api-url-val');
    const audWrap = document.getElementById('admin-audit-wrap');
    if (apiEl) apiEl.textContent = window.BORROWBOX_CONFIG.API_BASE_URL;
    audWrap.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div></div>';

    try {
      const [me, logsRes] = await Promise.all([
        window.api.get('/auth/me'),
        window.api.get('/admin/audit-logs?page=0&size=25')
      ]);
      accEl.innerHTML = `
        <div class="summary-row"><span>Full Name</span><strong>${window.utils.escapeHtml(me.fullName)}</strong></div>
        <div class="summary-row"><span>Email</span><strong>${window.utils.escapeHtml(me.email)}</strong></div>
        <div class="summary-row"><span>City</span><strong>${window.utils.escapeHtml(me.city || 'Hyderabad')}</strong></div>
        <div class="summary-row"><span>Roles</span><strong>${(me.roles || []).join(', ')}</strong></div>
      `;

      const logs = (logsRes && logsRes.items) || [];
      audWrap.innerHTML = logs.length
        ? `<div class="table-wrap"><table><thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Target</th><th>Details</th></tr></thead><tbody>
            ${logs.map((l) => `
              <tr>
                <td>${window.utils.formatDateTime(l.createdAt)}</td>
                <td>${window.utils.escapeHtml(l.actorEmail || 'System')}</td>
                <td><span class="badge badge-outline">${window.utils.escapeHtml(l.action)}</span></td>
                <td>${window.utils.escapeHtml((l.targetType || '') + (l.targetId ? ' #' + l.targetId : ''))}</td>
                <td>${window.utils.escapeHtml(l.details || '')}</td>
              </tr>
            `).join('')}
           </tbody></table></div>`
        : '<p style="color:var(--text-secondary);margin:0">No audit logs recorded yet.</p>';
    } catch (err) {
      audWrap.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  function debounce(fn, ms = 300) {
    let timer;
    return () => { clearTimeout(timer); timer = setTimeout(fn, ms); };
  }

  document.getElementById('admin-user-search').addEventListener('input', debounce(loadUsers));
  document.getElementById('admin-user-status').addEventListener('change', loadUsers);
  document.getElementById('admin-prod-search').addEventListener('input', debounce(loadProducts));
  document.getElementById('admin-prod-status').addEventListener('change', loadProducts);
  document.getElementById('admin-book-search').addEventListener('input', debounce(loadBookings));
  document.getElementById('admin-book-status').addEventListener('change', loadBookings);
  document.getElementById('admin-disp-status').addEventListener('change', loadDisputes);

  const topSearchInput = document.getElementById('admin-topbar-search-input');
  if (topSearchInput) {
    topSearchInput.addEventListener('keydown', (e) => {
      if (e.key !== 'Enter') return;
      e.preventDefault();
      const term = topSearchInput.value.trim();
      if (currentTab === 'users') {
        document.getElementById('admin-user-search').value = term;
        loadUsers();
      } else if (currentTab === 'bookings') {
        document.getElementById('admin-book-search').value = term;
        loadBookings();
      } else {
        document.getElementById('admin-prod-search').value = term;
        if (currentTab !== 'products') window.switchAdminTab('products');
        else loadProducts();
      }
    });
  }

  await loadOverview();
});
