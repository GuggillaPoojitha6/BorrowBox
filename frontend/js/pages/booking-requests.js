document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('bookings');

  let statusFilter = '';
  const listEl = document.getElementById('requests-list');
  const modal = document.getElementById('req-detail-modal');
  document.getElementById('close-req-modal').addEventListener('click', () => modal.classList.remove('open'));
  modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });

  let loadedMap = {};

  async function loadRequests() {
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading booking requests...</span></div>';
    try {
      const qs = statusFilter ? `?status=${statusFilter}&size=40` : '?size=40';
      const res = await window.api.get('/bookings/owner/requests' + qs);
      const items = (res && res.items) || [];
      loadedMap = {};
      items.forEach((b) => { loadedMap[b.bookingId] = b; });

      if (!items.length) {
        listEl.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="inbox" style="width:26px;height:26px"></i></div>
            <h3>No booking requests here</h3>
            <p>Incoming requests from borrowers will appear in this list.</p>
          </div>
        `;
      } else {
        listEl.innerHTML = items.map((b) => `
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
              <div style="display:flex;align-items:center;gap:8px;margin-top:8px">
                ${window.utils.renderAvatar(b.borrower, 28)}
                <span style="font-size:0.9rem">
                  <strong>${window.utils.escapeHtml(b.borrower.fullName)}</strong>
                  (<a href="reviews.html?userId=${b.borrower.userId}" style="color:var(--accent)">★ ${b.borrower.averageRating || 0}</a>)
                </span>
              </div>
              <div style="font-size:0.88rem;color:var(--text-secondary);margin-top:6px">
                Dates: <strong>${b.startDate} → ${b.endDate}</strong> (${b.rentalDays} day${b.rentalDays === 1 ? '' : 's'}) •
                Est. Rent: <strong style="color:var(--text-dark)">${window.utils.formatCurrency(b.totalRent)}</strong>
                (Deposit: ${window.utils.formatCurrency(b.securityDeposit)})
              </div>
              ${b.borrowerMessage ? `<div style="margin-top:6px;font-size:0.86rem;background:var(--bg-secondary);padding:8px 10px;border-radius:8px">"${window.utils.escapeHtml(b.borrowerMessage)}"</div>` : ''}
            </div>
            <div class="booking-actions">
              ${b.bookingStatus === 'PENDING' ? `
                <button type="button" class="btn btn-primary btn-sm" onclick="window.ownerBookingAction(${b.bookingId}, 'accept')">Accept</button>
                <button type="button" class="btn btn-secondary btn-sm" onclick="window.ownerBookingAction(${b.bookingId}, 'reject')">Reject</button>
              ` : ''}
              ${b.bookingStatus === 'ACCEPTED' ? `
                <button type="button" class="btn btn-mint btn-sm" onclick="window.ownerBookingAction(${b.bookingId}, 'complete')">Mark Completed</button>
              ` : ''}
              ${b.bookingStatus === 'COMPLETED' && !b.reviewedByCurrentUser ? `
                <a href="reviews.html?bookingId=${b.bookingId}&userId=${b.borrower.userId}" class="btn btn-mint btn-sm">Review Borrower</a>
              ` : ''}
              <button type="button" class="btn btn-outline btn-sm" onclick="window.viewBookingModal(${b.bookingId})">View Details</button>
            </div>
          </div>
        `).join('');
      }
      window.utils.renderIcons();
    } catch (err) {
      listEl.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  window.ownerBookingAction = async (bookingId, action) => {
    try {
      await window.api.patch(`/bookings/${bookingId}/${action}`);
      window.utils.showToast(`Booking ${action}ed successfully`);
      loadRequests();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  window.viewBookingModal = (bookingId) => {
    const b = loadedMap[bookingId];
    if (!b) return;
    document.getElementById('req-detail-body').innerHTML = `
      <div class="card-muted" style="margin-bottom:14px">
        <strong>${window.utils.escapeHtml(b.productTitle)}</strong>
        <div style="margin-top:4px;font-size:0.88rem;color:var(--text-secondary)">${window.utils.escapeHtml(b.productArea)}, ${window.utils.escapeHtml(b.productCity)}</div>
      </div>
      <div class="summary-row"><span>Status</span>${window.utils.statusBadge(b.bookingStatus)}</div>
      <div class="summary-row"><span>Borrower</span><strong>${window.utils.escapeHtml(b.borrower.fullName)} (${window.utils.escapeHtml(b.borrower.mobileNumber || '')})</strong></div>
      <div class="summary-row"><span>Dates</span><strong>${b.startDate} to ${b.endDate} (${b.rentalDays} days)</strong></div>
      <div class="summary-row"><span>Daily Rent</span><strong>${window.utils.formatCurrency(b.dailyRent)}</strong></div>
      <div class="summary-row"><span>Estimated Rental Total</span><strong>${window.utils.formatCurrency(b.totalRent)}</strong></div>
      <div class="summary-row"><span>Security Deposit (informational)</span><strong>${window.utils.formatCurrency(b.securityDeposit)}</strong></div>
      ${b.borrowerMessage ? `<div style="margin-top:12px"><strong>Message:</strong><p style="margin:4px 0 0;color:var(--text-secondary)">${window.utils.escapeHtml(b.borrowerMessage)}</p></div>` : ''}
      <div style="margin-top:16px;display:flex;justify-content:flex-end;gap:10px">
        <a href="disputes.html?bookingId=${b.bookingId}" class="btn btn-outline btn-sm">Raise Dispute</a>
      </div>
    `;
    modal.classList.add('open');
  };

  document.querySelectorAll('#req-tabs .tab-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#req-tabs .tab-btn').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      statusFilter = btn.dataset.status;
      loadRequests();
    });
  });

  await loadRequests();
});
