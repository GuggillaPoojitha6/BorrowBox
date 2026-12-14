document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  localStorage.setItem('bb_active_role', 'OWNER');
  await window.navbar.render('home');

  const user = window.auth.getUser();
  if (user) {
    document.getElementById('owner-welcome').textContent = `Welcome, ${user.fullName}`;
  }

  try {
    const data = await window.api.get('/products/owner/dashboard');
    const stats = [
      { label: 'Total Listings', value: data.totalListings, icon: 'boxes' },
      { label: 'Active Listings', value: data.activeListings, icon: 'check-circle' },
      { label: 'Paused Listings', value: data.pausedListings, icon: 'pause-circle' },
      { label: 'Pending Booking Requests', value: data.pendingBookingRequests, icon: 'clock' },
      { label: 'Accepted Bookings', value: data.acceptedBookings, icon: 'calendar-check' },
      { label: 'Completed Rentals', value: data.completedRentals, icon: 'award' }
    ];

    document.getElementById('owner-stats-grid').innerHTML = stats.map((s) => `
      <div class="stat-card">
        <div>
          <div class="stat-value">${s.value}</div>
          <div class="stat-label">${s.label}</div>
        </div>
        <div class="stat-icon"><i data-lucide="${s.icon}" style="width:22px;height:22px"></i></div>
      </div>
    `).join('');

    const recentEl = document.getElementById('owner-recent-activity');
    if (!data.recentActivity || !data.recentActivity.length) {
      recentEl.innerHTML = `
        <div class="empty-state">
          <div class="empty-state-icon"><i data-lucide="inbox" style="width:26px;height:26px"></i></div>
          <h3>No booking activity yet</h3>
          <p>Once borrowers request your items, their requests will appear here.</p>
          <a href="list-item.html" class="btn btn-primary btn-sm">List Your First Item</a>
        </div>
      `;
    } else {
      recentEl.innerHTML = data.recentActivity.map((b) => `
        <div class="booking-card">
          ${b.productImageUrl
            ? `<img class="booking-thumb" src="${window.utils.escapeHtml(window.api.resolveAssetUrl(b.productImageUrl))}" alt="">`
            : `<div class="booking-thumb product-card-placeholder"><i data-lucide="package"></i></div>`
          }
          <div>
            <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
              <strong>${window.utils.escapeHtml(b.productTitle)}</strong>
              ${window.utils.statusBadge(b.bookingStatus)}
            </div>
            <div style="font-size:0.88rem;color:var(--text-secondary);margin-top:4px">
              Borrower: <strong>${window.utils.escapeHtml(b.borrower.fullName)}</strong> •
              ${b.startDate} → ${b.endDate} (${b.rentalDays} day${b.rentalDays === 1 ? '' : 's'})
            </div>
            <div style="font-size:0.88rem;margin-top:4px">
              Estimated rent: <strong style="color:var(--accent)">${window.utils.formatCurrency(b.totalRent)}</strong>
            </div>
          </div>
          <div class="booking-actions">
            <a href="booking-requests.html" class="btn btn-outline btn-sm">Review</a>
          </div>
        </div>
      `).join('');
    }
    window.utils.renderIcons();
  } catch (err) {
    document.getElementById('owner-stats-grid').innerHTML = `<div class="alert alert-error" style="grid-column:1/-1">${window.utils.escapeHtml(err.message)}</div>`;
  }
});
