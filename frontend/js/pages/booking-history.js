document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('booking-history');

  const searchInput = document.getElementById('history-search');
  const statusSelect = document.getElementById('history-status');
  const wrap = document.getElementById('history-table-wrap');
  const modal = document.getElementById('history-modal');
  document.getElementById('close-history-modal').addEventListener('click', () => modal.classList.remove('open'));
  modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });

  const currentUser = window.auth.getUser();
  let map = {};

  async function loadHistory() {
    wrap.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading booking history...</span></div>';
    const qs = new URLSearchParams({ size: '50' });
    if (searchInput.value.trim()) qs.set('q', searchInput.value.trim());
    if (statusSelect.value) qs.set('status', statusSelect.value);

    try {
      const res = await window.api.get('/bookings/history?' + qs.toString());
      const items = (res && res.items) || [];
      map = {};
      items.forEach((b) => { map[b.bookingId] = b; });

      if (!items.length) {
        wrap.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="history" style="width:26px;height:26px"></i></div>
            <h3>No booking history matches your filter</h3>
            <p>Your past and active bookings will appear here.</p>
          </div>
        `;
      } else {
        wrap.innerHTML = `
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Booked On</th>
                  <th>Product</th>
                  <th>Role</th>
                  <th>Counterparty</th>
                  <th>Rental Dates</th>
                  <th>Est. Amount</th>
                  <th>Status</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                ${items.map((b) => {
                  const amOwner = currentUser && b.owner.userId === currentUser.userId;
                  const other = amOwner ? b.borrower : b.owner;
                  return `
                    <tr>
                      <td>${window.utils.formatDate(b.requestedAt)}</td>
                      <td><strong>${window.utils.escapeHtml(b.productTitle)}</strong></td>
                      <td><span class="badge badge-outline">${amOwner ? 'Owner' : 'Borrower'}</span></td>
                      <td>${window.utils.escapeHtml(other.fullName)}</td>
                      <td>${b.startDate} → ${b.endDate} (${b.rentalDays}d)</td>
                      <td><strong>${window.utils.formatCurrency(b.totalRent)}</strong></td>
                      <td>${window.utils.statusBadge(b.bookingStatus)}</td>
                      <td><button type="button" class="btn btn-outline btn-sm" onclick="window.openHistoryDetail(${b.bookingId})">Details</button></td>
                    </tr>
                  `;
                }).join('')}
              </tbody>
            </table>
          </div>
        `;
      }
      window.utils.renderIcons();
    } catch (err) {
      wrap.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  window.openHistoryDetail = (id) => {
    const b = map[id];
    if (!b) return;
    document.getElementById('history-modal-body').innerHTML = `
      <div class="summary-row"><span>Booking ID</span><strong>#${b.bookingId}</strong></div>
      <div class="summary-row"><span>Product</span><strong>${window.utils.escapeHtml(b.productTitle)}</strong></div>
      <div class="summary-row"><span>Location</span><strong>${window.utils.escapeHtml(b.productArea)}, ${window.utils.escapeHtml(b.productCity)}</strong></div>
      <div class="summary-row"><span>Owner</span><strong>${window.utils.escapeHtml(b.owner.fullName)}</strong></div>
      <div class="summary-row"><span>Borrower</span><strong>${window.utils.escapeHtml(b.borrower.fullName)}</strong></div>
      <div class="summary-row"><span>Dates</span><strong>${b.startDate} to ${b.endDate} (${b.rentalDays} days)</strong></div>
      <div class="summary-row"><span>Rental Amount</span><strong>${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong></div>
      <div class="summary-row"><span>Security Deposit</span><strong>${window.utils.formatCurrency(b.securityDeposit)}</strong></div>
      <div class="summary-row"><span>Status</span>${window.utils.statusBadge(b.bookingStatus)}</div>
      ${b.payment ? `<div class="summary-row"><span>Manual Exchange</span><span>${window.utils.statusBadge(b.payment.paymentStatus)}</span></div>` : ''}
      ${b.deposit ? `<div class="summary-row"><span>Deposit Ledger</span><span>${window.utils.statusBadge(b.deposit.refundStatus)}</span></div>` : ''}
      ${b.statusHistory && b.statusHistory.length ? `
        <div style="margin-top:14px">
          <strong>Status History</strong>
          <div class="timeline-list">
            ${b.statusHistory.map((h) => `
              <div class="timeline-item">
                <div><strong>${window.utils.escapeHtml(h.toStatus)}</strong> • <span style="color:var(--text-secondary)">${window.utils.formatDateTime(h.changedAt)}</span></div>
                <div style="font-size:0.82rem;color:var(--text-secondary)">${window.utils.escapeHtml(h.notes || '')}</div>
              </div>
            `).join('')}
          </div>
        </div>
      ` : ''}
      <div style="margin-top:16px;display:flex;justify-content:flex-end;gap:8px;flex-wrap:wrap">
        <a href="product-details.html?id=${b.productId}" class="btn btn-outline btn-sm">View Product</a>
        <a href="disputes.html?bookingId=${b.bookingId}" class="btn btn-secondary btn-sm">Raise Dispute</a>
      </div>
    `;
    modal.classList.add('open');
  };

  let timer;
  searchInput.addEventListener('input', () => {
    clearTimeout(timer);
    timer = setTimeout(loadHistory, 300);
  });
  statusSelect.addEventListener('change', loadHistory);

  await loadHistory();
});
