document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('bookings');

  let statusFilter = '';
  const listEl = document.getElementById('my-bookings-list');

  async function loadBookings() {
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading your bookings...</span></div>';
    try {
      const qs = statusFilter ? `?status=${statusFilter}&size=40` : '?size=40';
      const res = await window.api.get('/bookings/my-requests' + qs);
      const items = (res && res.items) || [];

      if (!items.length) {
        listEl.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="calendar" style="width:26px;height:26px"></i></div>
            <h3>No bookings found</h3>
            <p>Browse household items, furniture, or outdoor gear in your city to make a request.</p>
            <a href="home.html" class="btn btn-primary btn-sm">Browse Listings</a>
          </div>
        `;
      } else {
        listEl.innerHTML = items.map((b) => {
          const canCancel = b.bookingStatus === 'PENDING' || b.bookingStatus === 'ACCEPTED';
          return `
            <div class="booking-card">
              <a href="product-details.html?id=${b.productId}">
                ${b.productImageUrl
                  ? `<img class="booking-thumb" src="${window.utils.escapeHtml(window.api.resolveAssetUrl(b.productImageUrl))}" alt="">`
                  : `<div class="booking-thumb product-card-placeholder"><i data-lucide="package"></i></div>`
                }
              </a>
              <div>
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
                  <a href="product-details.html?id=${b.productId}"><strong>${window.utils.escapeHtml(b.productTitle)}</strong></a>
                  ${window.utils.statusBadge(b.bookingStatus)}
                </div>
                <div style="display:flex;align-items:center;gap:8px;margin-top:8px">
                  ${window.utils.renderAvatar(b.owner, 26)}
                  <span style="font-size:0.88rem">
                    Owner: <strong>${window.utils.escapeHtml(b.owner.fullName)}</strong>
                    ${b.bookingStatus === 'ACCEPTED' || b.bookingStatus === 'COMPLETED' ? ' • ' + window.utils.escapeHtml(b.owner.mobileNumber || '') : ''}
                  </span>
                </div>
                <div style="font-size:0.88rem;color:var(--text-secondary);margin-top:6px">
                  ${b.startDate} → ${b.endDate} (${b.rentalDays} day${b.rentalDays === 1 ? '' : 's'}) •
                  Rental amount: <strong style="color:var(--text-dark)">${window.utils.formatCurrency(b.totalRent)}</strong>
                  ${Number(b.securityDeposit) > 0 ? ' • Deposit: ' + window.utils.formatCurrency(b.securityDeposit) : ''}
                </div>
              </div>
              <div class="booking-actions">
                ${canCancel ? `<button type="button" class="btn btn-secondary btn-sm" onclick="window.cancelMyBooking(${b.bookingId})">Cancel Booking</button>` : ''}
                ${b.bookingStatus === 'COMPLETED' && !b.reviewedByCurrentUser
                  ? `<a href="reviews.html?bookingId=${b.bookingId}&userId=${b.owner.userId}" class="btn btn-mint btn-sm">Leave Review</a>`
                  : ''}
                ${b.bookingStatus === 'ACCEPTED' || b.bookingStatus === 'COMPLETED'
                  ? `<a href="disputes.html?bookingId=${b.bookingId}" class="btn btn-outline btn-sm">Raise Dispute</a>`
                  : ''}
                <a href="product-details.html?id=${b.productId}" class="btn btn-outline btn-sm">View Item</a>
              </div>
            </div>
          `;
        }).join('');
      }
      window.utils.renderIcons();
    } catch (err) {
      listEl.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  window.cancelMyBooking = async (bookingId) => {
    if (!confirm('Cancel this booking request?')) return;
    try {
      await window.api.patch(`/bookings/${bookingId}/cancel`);
      window.utils.showToast('Booking cancelled');
      loadBookings();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  document.querySelectorAll('#my-bookings-tabs .tab-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#my-bookings-tabs .tab-btn').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      statusFilter = btn.dataset.status;
      loadBookings();
    });
  });

  await loadBookings();
});
