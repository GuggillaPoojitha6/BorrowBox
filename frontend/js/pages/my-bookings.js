document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  localStorage.setItem('bb_active_role', 'BORROWER');
  await window.navbar.render('my-bookings');

  let statusFilter = '';
  let loadedMap = {};
  const listEl = document.getElementById('my-bookings-list');
  const modal = document.getElementById('booking-action-modal');
  const modalTitle = document.getElementById('booking-modal-title');
  const modalBody = document.getElementById('booking-modal-body');
  const ledgerSection = document.getElementById('borrower-ledger-section');
  const ledgerBtn = document.getElementById('toggle-ledger-btn');

  document.getElementById('close-booking-modal').addEventListener('click', () => modal.classList.remove('open'));
  modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });

  function canCancelBooking(b) {
    if (b.bookingStatus === 'PENDING') return true;
    if (b.bookingStatus === 'APPROVED') {
      return !b.payment || b.payment.paymentStatus === 'PENDING';
    }
    return false;
  }

  function renderBookingMeta(b) {
    const parts = [];
    if (b.payment) {
      parts.push(`<span>Exchange: <strong>${window.utils.escapeHtml(window.utils.formatPaymentStatusLabel(b.payment.paymentStatus))}</strong></span>`);
    }
    if (b.deposit) {
      parts.push(`<span>Deposit: <strong>${window.utils.escapeHtml(window.utils.formatDepositStatusLabel(b.deposit.refundStatus))}</strong></span>`);
    }
    if (b.pickupDetailsVisible) {
      parts.push(`<span>Pickup: <strong>${window.utils.escapeHtml(b.pickupAddress || '')}</strong>${b.pickupCode ? ` • Code: <code>${window.utils.escapeHtml(b.pickupCode)}</code>` : ''}</span>`);
    }
    return parts.length
      ? `<div style="margin-top:8px;display:flex;flex-direction:column;gap:4px;font-size:0.84rem;color:var(--text-secondary)">${parts.join('')}</div>`
      : '';
  }

  async function loadBookings() {
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading your bookings...</span></div>';
    try {
      const qs = statusFilter ? `?status=${encodeURIComponent(statusFilter)}&size=40` : '?size=40';
      const res = await window.api.get('/bookings/my-requests' + qs);
      const items = (res && res.items) || [];
      loadedMap = {};
      items.forEach((b) => { loadedMap[b.bookingId] = b; });

      if (!items.length) {
        listEl.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="calendar" style="width:26px;height:26px"></i></div>
            <h3>No bookings found</h3>
            <p>Browse power tools, DSLR cameras, electronics, or audio gear in your city to send a request.</p>
            <a href="home.html" class="btn btn-primary btn-sm">Browse Listings</a>
          </div>
        `;
      } else {
        listEl.innerHTML = items.map((b) => {
          const canCancel = canCancelBooking(b);
          const pStatus = b.payment ? b.payment.paymentStatus : null;
          const canReportExchange = b.bookingStatus === 'APPROVED' && (!pStatus || pStatus === 'PENDING');
          const waitingOwnerAck = b.bookingStatus === 'APPROVED' && pStatus === 'BORROWER_REPORTED';
          const canRequestReturn = b.bookingStatus === 'ACTIVE';
          const canDispute = ['APPROVED', 'CONFIRMED', 'ACTIVE', 'RETURN_REQUESTED', 'RETURNED', 'COMPLETED'].includes(b.bookingStatus);

          return `
            <div class="booking-card">
              <a href="product-details.html?id=${b.productId}">
                <img class="booking-thumb" src="${window.utils.escapeHtml(b.productImageUrl ? window.api.resolveAssetUrl(b.productImageUrl) : window.utils.getProductFallbackImage({ title: b.productTitle }))}" alt="">
              </a>
              <div>
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
                  <a href="product-details.html?id=${b.productId}"><strong>#${b.bookingId} • ${window.utils.escapeHtml(b.productTitle)}</strong></a>
                  ${window.utils.statusBadge(b.bookingStatus)}
                  ${b.payment ? window.utils.statusBadge(b.payment.paymentStatus) : ''}
                </div>

                ${window.utils.renderBookingStepper(b.bookingStatus)}

                <div style="display:flex;align-items:center;gap:8px;margin-top:6px">
                  ${window.utils.renderAvatar(b.owner, 26)}
                  <span style="font-size:0.88rem">
                    Owner: <strong>${window.utils.escapeHtml(b.owner.fullName)}</strong>
                    ${b.pickupDetailsVisible && b.owner.mobileNumber ? ' • ' + window.utils.escapeHtml(b.owner.mobileNumber) : ''}
                  </span>
                </div>

                <div style="font-size:0.88rem;color:var(--text-secondary);margin-top:6px">
                  ${b.startDate} → ${b.endDate} (${b.rentalDays} day${b.rentalDays === 1 ? '' : 's'}) •
                  Rent: <strong style="color:var(--text-dark)">${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong>
                  ${Number(b.securityDeposit) > 0 ? ' • Deposit: ' + window.utils.formatCurrency(b.securityDeposit) : ''}
                  • Total: <strong style="color:var(--accent)">${window.utils.formatCurrency(b.totalAmount || b.totalRent)}</strong>
                </div>

                ${renderBookingMeta(b)}

                ${waitingOwnerAck ? `
                  <div class="alert alert-warn" style="margin:10px 0 0;padding:8px 12px;font-size:0.83rem">
                    You reported the manual exchange. Waiting for owner acknowledgement before status becomes <strong>CONFIRMED</strong> and pickup is permitted.
                  </div>
                ` : ''}

                ${b.bookingStatus === 'CONFIRMED' ? `
                  <div class="alert alert-mint" style="margin:10px 0 0;padding:8px 12px;font-size:0.83rem">
                    Exchange acknowledged by both parties! Meet the owner at the pickup location with code <code>${window.utils.escapeHtml(b.pickupCode || '')}</code> to begin rental.
                  </div>
                ` : ''}
              </div>

              <div class="booking-actions">
                ${canReportExchange ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.openReportExchangeModal(${b.bookingId})">Report Manual Exchange</button>` : ''}
                ${canRequestReturn ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.openRequestReturnModal(${b.bookingId})">Request Return</button>` : ''}
                ${canCancel ? `<button type="button" class="btn btn-secondary btn-sm" onclick="window.cancelMyBooking(${b.bookingId})">Cancel Booking</button>` : ''}
                ${b.bookingStatus === 'COMPLETED' && !b.reviewedByCurrentUser
                  ? `<a href="reviews.html?bookingId=${b.bookingId}&userId=${b.owner.userId}" class="btn btn-mint btn-sm">Leave Review</a>`
                  : ''}
                <button type="button" class="btn btn-outline btn-sm" onclick="window.messageBookingParty(${b.productId}, ${b.bookingId})">
                  <i data-lucide="message-circle" style="width:14px;height:14px"></i> Message
                </button>
                ${canDispute ? `<a href="disputes.html?bookingId=${b.bookingId}" class="btn btn-outline btn-sm">Raise Dispute</a>` : ''}
                <button type="button" class="btn btn-outline btn-sm" onclick="window.openBorrowerBookingDetail(${b.bookingId})">Details</button>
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

  window.openReportExchangeModal = (bookingId) => {
    const b = loadedMap[bookingId];
    if (!b) return;
    modalTitle.textContent = `Report Manual Exchange (#${bookingId})`;
    modalBody.innerHTML = `
      <div class="alert alert-warn">
        <strong>Important:</strong> Only submit this after you have directly handed over or transferred the agreed rental and security deposit to <strong>${window.utils.escapeHtml(b.owner.fullName)}</strong>. BorrowBox records this as <em>Reported by Borrower</em> until the owner acknowledges receipt.
      </div>
      <div class="price-summary-box">
        <div class="summary-row"><span>Rental Amount</span><strong>${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong></div>
        <div class="summary-row"><span>Security Deposit</span><strong>${window.utils.formatCurrency(b.securityDeposit || 0)}</strong></div>
        <div class="summary-row total"><span>Total Agreed Exchange</span><strong>${window.utils.formatCurrency(b.totalAmount || b.totalRent)}</strong></div>
      </div>
      <form id="report-exchange-form">
        <div class="form-group">
          <label class="form-label" for="exchange-notes">Exchange Notes (optional)</label>
          <textarea class="form-textarea" id="exchange-notes" placeholder="e.g., Settled in cash at Madhapur meetup / Direct bank ref note..."></textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block" id="confirm-exchange-submit">Submit Exchange Report</button>
      </form>
    `;
    modal.classList.add('open');
    document.getElementById('report-exchange-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const btn = document.getElementById('confirm-exchange-submit');
      btn.disabled = true;
      btn.textContent = 'Submitting...';
      try {
        await window.api.post(`/bookings/${bookingId}/confirm`, {
          notes: document.getElementById('exchange-notes').value.trim() || null
        });
        modal.classList.remove('open');
        window.utils.showToast('Manual exchange reported. Awaiting owner acknowledgement.');
        loadBookings();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
        btn.disabled = false;
        btn.textContent = 'Submit Exchange Report';
      }
    });
  };

  window.openRequestReturnModal = (bookingId) => {
    const b = loadedMap[bookingId];
    if (!b) return;
    modalTitle.textContent = `Request Return (#${bookingId})`;
    modalBody.innerHTML = `
      <p class="page-subtitle" style="margin-bottom:14px">Notify <strong>${window.utils.escapeHtml(b.owner.fullName)}</strong> that you are ready to return <strong>${window.utils.escapeHtml(b.productTitle)}</strong> for condition inspection.</p>
      <form id="request-return-form">
        <div class="form-group">
          <label class="form-label" for="return-req-notes">Handover Notes (optional)</label>
          <textarea class="form-textarea" id="return-req-notes" placeholder="Preferred return time or condition note..."></textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block" id="submit-return-req">Send Return Request</button>
      </form>
    `;
    modal.classList.add('open');
    document.getElementById('request-return-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const btn = document.getElementById('submit-return-req');
      btn.disabled = true;
      try {
        await window.api.post(`/bookings/${bookingId}/request-return`, {
          notes: document.getElementById('return-req-notes').value.trim() || null
        });
        modal.classList.remove('open');
        window.utils.showToast('Return request sent to owner.');
        loadBookings();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
        btn.disabled = false;
      }
    });
  };

  window.openBorrowerBookingDetail = (bookingId) => {
    const b = loadedMap[bookingId];
    if (!b) return;
    modalTitle.textContent = `Booking #${b.bookingId} Details`;
    modalBody.innerHTML = `
      <div class="card-muted" style="margin-bottom:14px">
        <strong>${window.utils.escapeHtml(b.productTitle)}</strong>
        <div style="font-size:0.86rem;color:var(--text-secondary);margin-top:4px">${window.utils.escapeHtml(b.productArea)}, ${window.utils.escapeHtml(b.productCity)}</div>
      </div>
      <div class="summary-row"><span>Booking Status</span>${window.utils.statusBadge(b.bookingStatus)}</div>
      <div class="summary-row"><span>Dates</span><strong>${b.startDate} → ${b.endDate} (${b.rentalDays}d)</strong></div>
      <div class="summary-row"><span>Rental Amount</span><strong>${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong></div>
      <div class="summary-row"><span>Security Deposit</span><strong>${window.utils.formatCurrency(b.securityDeposit || 0)}</strong></div>
      <div class="summary-row"><span>Total Exchange</span><strong>${window.utils.formatCurrency(b.totalAmount || b.totalRent)}</strong></div>
      ${b.pickupDetailsVisible ? `
        <div class="summary-row"><span>Pickup Address</span><strong>${window.utils.escapeHtml(b.pickupAddress || '')}</strong></div>
        ${b.pickupCode ? `<div class="summary-row"><span>Pickup Code</span><code>${window.utils.escapeHtml(b.pickupCode)}</code></div>` : ''}
      ` : ''}
      ${b.payment ? `
        <div class="card-muted" style="margin-top:12px">
          <strong>Manual Exchange Ledger</strong>
          <div class="summary-row"><span>Status</span>${window.utils.statusBadge(b.payment.paymentStatus)}</div>
          <div style="font-size:0.84rem;color:var(--text-secondary);margin-top:4px">${window.utils.escapeHtml(window.utils.formatPaymentStatusLabel(b.payment.paymentStatus))}</div>
          ${b.payment.notes ? `<div style="font-size:0.82rem;margin-top:4px"><em>"${window.utils.escapeHtml(b.payment.notes)}"</em></div>` : ''}
        </div>
      ` : ''}
      ${b.deposit ? `
        <div class="card-muted" style="margin-top:10px">
          <strong>Deposit Ledger</strong>
          <div class="summary-row"><span>Status</span>${window.utils.statusBadge(b.deposit.refundStatus)}</div>
          <div style="font-size:0.84rem;color:var(--text-secondary)">${window.utils.escapeHtml(b.deposit.reason || window.utils.formatDepositStatusLabel(b.deposit.refundStatus))}</div>
        </div>
      ` : ''}
      ${b.pickupReport ? `
        <div class="card-muted" style="margin-top:10px">
          <strong>Pickup Condition Report</strong>
          <div style="font-size:0.84rem;margin-top:4px">${window.utils.escapeHtml(b.pickupReport.conditionNotes)}</div>
        </div>
      ` : ''}
      ${b.returnReport ? `
        <div class="card-muted" style="margin-top:10px">
          <strong>Return Inspection Report</strong>
          <div style="font-size:0.84rem;margin-top:4px">${window.utils.escapeHtml(b.returnReport.conditionNotes)}</div>
          ${b.returnReport.damageFound ? `<div style="font-size:0.83rem;color:#B42318;margin-top:4px">Proposed deduction: ${window.utils.formatCurrency(b.returnReport.deductionAmount || 0)}</div>` : ''}
        </div>
      ` : ''}
      ${b.statusHistory && b.statusHistory.length ? `
        <div style="margin-top:14px">
          <strong>Status Timeline</strong>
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
    `;
    modal.classList.add('open');
  };

  window.messageBookingParty = async (productId, bookingId) => {
    try {
      const conv = await window.api.post('/conversations', {
        itemId: Number(productId),
        bookingId: Number(bookingId)
      });
      window.location.href = 'messages.html?conversationId=' + conv.conversationId;
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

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

  ledgerBtn.addEventListener('click', async () => {
    const isVisible = ledgerSection.style.display !== 'none';
    if (isVisible) {
      ledgerSection.style.display = 'none';
      return;
    }
    ledgerSection.style.display = 'block';
    ledgerSection.innerHTML = '<div class="card"><div class="spinner-wrap"><div class="spinner"></div><span>Loading ledger records...</span></div></div>';
    try {
      const [payments, deposits] = await Promise.all([
        window.api.get('/bookings/payments'),
        window.api.get('/bookings/deposits')
      ]);
      ledgerSection.innerHTML = `
        <div class="grid-2">
          <div class="card">
            <h3 style="margin:0 0 10px">Manual Exchange Records (${(payments || []).length})</h3>
            ${(payments && payments.length) ? payments.slice(0, 8).map((p) => `
              <div style="padding:10px 0;border-bottom:1px solid var(--border);font-size:0.86rem">
                <div style="display:flex;justify-content:space-between;gap:8px;align-items:center">
                  <strong>#${p.bookingId} • ${window.utils.escapeHtml(p.itemTitle)}</strong>
                  ${window.utils.statusBadge(p.paymentStatus)}
                </div>
                <div style="color:var(--text-secondary);margin-top:3px">
                  Amount: <strong>${window.utils.formatCurrency(p.totalAmount)}</strong> • ${window.utils.escapeHtml(window.utils.formatPaymentStatusLabel(p.paymentStatus))}
                </div>
              </div>
            `).join('') : '<p style="color:var(--text-secondary);margin:0">No manual exchange records yet.</p>'}
          </div>
          <div class="card">
            <h3 style="margin:0 0 10px">Security Deposit Records (${(deposits || []).length})</h3>
            ${(deposits && deposits.length) ? deposits.slice(0, 8).map((d) => `
              <div style="padding:10px 0;border-bottom:1px solid var(--border);font-size:0.86rem">
                <div style="display:flex;justify-content:space-between;gap:8px;align-items:center">
                  <strong>#${d.bookingId} • ${window.utils.escapeHtml(d.itemTitle)}</strong>
                  ${window.utils.statusBadge(d.refundStatus)}
                </div>
                <div style="color:var(--text-secondary);margin-top:3px">
                  Deposit: <strong>${window.utils.formatCurrency(d.depositAmount)}</strong> • ${window.utils.escapeHtml(d.reason || window.utils.formatDepositStatusLabel(d.refundStatus))}
                </div>
              </div>
            `).join('') : '<p style="color:var(--text-secondary);margin:0">No deposit records yet.</p>'}
          </div>
        </div>
      `;
    } catch (err) {
      ledgerSection.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  });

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
