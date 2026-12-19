document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  localStorage.setItem('bb_active_role', 'OWNER');
  await window.navbar.render('dashboard');
  const statsGridEl = document.getElementById('owner-stats-grid');
  if (statsGridEl) statsGridEl.innerHTML = window.utils.renderStatSkeletons(8);

  const user = window.auth.getUser();
  if (user) {
    document.getElementById('owner-welcome').textContent = `Welcome, ${user.fullName}`;
  }

  try {
    const [data, payments, deposits] = await Promise.all([
      window.api.get('/products/owner/dashboard'),
      window.api.get('/bookings/payments').catch(() => []),
      window.api.get('/bookings/deposits').catch(() => [])
    ]);

    const stats = [
      { label: 'Total Listings', value: data.totalListings ?? 0, icon: 'boxes' },
      { label: 'Active Listings', value: data.activeListings ?? 0, icon: 'check-circle' },
      { label: 'Pending Requests', value: data.pendingBookingRequests ?? 0, icon: 'clock' },
      { label: 'Approved Bookings', value: data.approvedBookings ?? 0, icon: 'check' },
      { label: 'Exchange Awaiting Ack.', value: data.exchangeReportsAwaitingAck ?? 0, icon: 'hand-coins' },
      { label: 'Confirmed Bookings', value: data.confirmedBookings ?? 0, icon: 'calendar-check' },
      { label: 'Active Rentals', value: data.activeRentals ?? 0, icon: 'play-circle' },
      { label: 'Pending Returns', value: data.pendingReturns ?? 0, icon: 'rotate-ccw' },
      { label: 'Completed Rentals', value: data.completedRentals ?? 0, icon: 'award' },
      { label: 'Recorded Earnings', value: window.utils.formatCurrency(data.totalEarnings || 0), icon: 'indian-rupee' }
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
          <img class="booking-thumb" src="${window.utils.escapeHtml(b.productImageUrl ? window.api.resolveAssetUrl(b.productImageUrl) : window.utils.getProductFallbackImage({ title: b.productTitle }))}" alt="">
          <div>
            <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
              <strong>#${b.bookingId} • ${window.utils.escapeHtml(b.productTitle)}</strong>
              ${window.utils.statusBadge(b.bookingStatus)}
              ${b.payment ? window.utils.statusBadge(b.payment.paymentStatus) : ''}
            </div>
            <div style="font-size:0.88rem;color:var(--text-secondary);margin-top:4px">
              Borrower: <strong>${window.utils.escapeHtml(b.borrower.fullName)}</strong> •
              ${b.startDate} → ${b.endDate} (${b.rentalDays} day${b.rentalDays === 1 ? '' : 's'})
            </div>
            <div style="font-size:0.88rem;margin-top:4px">
              Rental amount: <strong style="color:var(--accent)">${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong>
              ${Number(b.securityDeposit) > 0 ? ` • Deposit: ${window.utils.formatCurrency(b.securityDeposit)}` : ''}
            </div>
            ${b.bookingStatus === 'APPROVED' && b.payment && b.payment.paymentStatus === 'BORROWER_REPORTED'
              ? '<div class="alert alert-mint" style="margin:6px 0 0;padding:6px 10px;font-size:0.8rem">Borrower has reported the manual exchange. Verify &amp; Confirm Money Received in Booking Requests.</div>'
              : ''}
          </div>
          <div class="booking-actions">
            <a href="booking-requests.html" class="btn btn-outline btn-sm">${b.bookingStatus === 'APPROVED' && b.payment && b.payment.paymentStatus === 'BORROWER_REPORTED' ? 'Confirm Money Received' : 'Manage'}</a>
          </div>
        </div>
      `).join('');
    }

    const payList = document.getElementById('owner-payments-list');
    const ownerPayments = (payments || []).slice(0, 8);
    payList.innerHTML = ownerPayments.length
      ? ownerPayments.map((p) => `
          <div style="padding:10px 0;border-bottom:1px solid var(--border);font-size:0.86rem">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px">
              <strong>#${p.bookingId} • ${window.utils.escapeHtml(p.itemTitle)}</strong>
              ${window.utils.statusBadge(p.paymentStatus)}
            </div>
            <div style="color:var(--text-secondary);margin-top:3px">
              ${window.utils.escapeHtml(p.payerName)} → ${window.utils.escapeHtml(p.payeeName)} •
              <strong>${window.utils.formatCurrency(p.totalAmount)}</strong>
            </div>
            <div style="font-size:0.78rem;color:var(--text-secondary)">${window.utils.escapeHtml(window.utils.formatPaymentStatusLabel(p.paymentStatus))}</div>
          </div>
        `).join('')
      : '<p style="color:var(--text-secondary);margin:0">No manual exchange records yet.</p>';

    const depList = document.getElementById('owner-deposits-list');
    const ownerDeposits = (deposits || []).slice(0, 8);
    depList.innerHTML = ownerDeposits.length
      ? ownerDeposits.map((d) => `
          <div style="padding:10px 0;border-bottom:1px solid var(--border);font-size:0.86rem">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px">
              <strong>#${d.bookingId} • ${window.utils.escapeHtml(d.itemTitle)}</strong>
              ${window.utils.statusBadge(d.refundStatus)}
            </div>
            <div style="color:var(--text-secondary);margin-top:3px">
              Deposit: <strong>${window.utils.formatCurrency(d.depositAmount)}</strong> • Borrower: ${window.utils.escapeHtml(d.borrowerName)}
            </div>
            <div style="font-size:0.78rem;color:var(--text-secondary)">${window.utils.escapeHtml(d.reason || window.utils.formatDepositStatusLabel(d.refundStatus))}</div>
          </div>
        `).join('')
      : '<p style="color:var(--text-secondary);margin:0">No deposit records yet.</p>';

    window.utils.renderIcons();
  } catch (err) {
    document.getElementById('owner-stats-grid').innerHTML = `<div class="alert alert-error" style="grid-column:1/-1">${window.utils.escapeHtml(err.message)}</div>`;
  }
});
