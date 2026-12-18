document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  localStorage.setItem('bb_active_role', 'OWNER');
  const params = new URLSearchParams(window.location.search);
  const viewMode = params.get('view') === 'rentals' ? 'rentals' : 'requests';
  await window.navbar.render(viewMode === 'rentals' ? 'my-rentals' : 'booking-requests');

  let statusFilter = params.get('status') || (viewMode === 'rentals' ? 'ACTIVE' : '');
  const titleEl = document.getElementById('owner-req-title');
  const subtitleEl = document.getElementById('owner-req-subtitle');
  if (viewMode === 'rentals' && titleEl && subtitleEl) {
    titleEl.textContent = 'My Rentals';
    subtitleEl.textContent = 'Track active handovers, inspect returned items, and complete rentals.';
  }
  document.querySelectorAll('#req-tabs .tab-btn').forEach((b) => {
    b.classList.toggle('active', b.dataset.status === statusFilter);
  });
  const listEl = document.getElementById('requests-list');
  const modal = document.getElementById('req-detail-modal');
  const modalTitle = document.getElementById('req-modal-title');
  const modalBody = document.getElementById('req-detail-body');

  document.getElementById('close-req-modal').addEventListener('click', () => modal.classList.remove('open'));
  modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });

  let loadedMap = {};

  async function loadRequests() {
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading booking requests...</span></div>';
    try {
      const qs = statusFilter ? `?status=${encodeURIComponent(statusFilter)}&size=40` : '?size=40';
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
        listEl.innerHTML = items.map((b) => {
          const pStatus = b.payment ? b.payment.paymentStatus : null;
          const canAcknowledge = b.bookingStatus === 'APPROVED' && pStatus === 'BORROWER_REPORTED';
          const waitingBorrowerReport = b.bookingStatus === 'APPROVED' && (!pStatus || pStatus === 'PENDING');
          const canVerifyPickup = b.bookingStatus === 'CONFIRMED';
          const canVerifyReturn = b.bookingStatus === 'RETURN_REQUESTED' || b.bookingStatus === 'ACTIVE';
          const canComplete = b.bookingStatus === 'RETURNED';
          const canDispute = ['APPROVED', 'CONFIRMED', 'ACTIVE', 'RETURN_REQUESTED', 'RETURNED', 'COMPLETED'].includes(b.bookingStatus);

          return `
            <div class="booking-card">
              <img class="booking-thumb" src="${window.utils.escapeHtml(b.productImageUrl ? window.api.resolveAssetUrl(b.productImageUrl) : window.utils.getProductFallbackImage({ title: b.productTitle }))}" alt="">
              <div>
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
                  <strong>#${b.bookingId} • ${window.utils.escapeHtml(b.productTitle)}</strong>
                  ${window.utils.statusBadge(b.bookingStatus)}
                  ${b.payment ? window.utils.statusBadge(b.payment.paymentStatus) : ''}
                </div>

                ${window.utils.renderBookingStepper(b.bookingStatus)}

                <div style="display:flex;align-items:center;gap:8px;margin-top:6px">
                  ${window.utils.renderAvatar(b.borrower, 28)}
                  <span style="font-size:0.9rem">
                    <strong>${window.utils.escapeHtml(b.borrower.fullName)}</strong>
                    (<a href="reviews.html?userId=${b.borrower.userId}" style="color:var(--accent)">★ ${b.borrower.averageRating || 0}</a>)
                    ${b.pickupDetailsVisible && b.borrower.mobileNumber ? ' • ' + window.utils.escapeHtml(b.borrower.mobileNumber) : ''}
                  </span>
                </div>

                <div style="font-size:0.88rem;color:var(--text-secondary);margin-top:6px">
                  Dates: <strong>${b.startDate} → ${b.endDate}</strong> (${b.rentalDays} day${b.rentalDays === 1 ? '' : 's'}) •
                  Rent: <strong style="color:var(--text-dark)">${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong>
                  • Deposit: <strong>${window.utils.formatCurrency(b.securityDeposit)}</strong>
                  • Total: <strong style="color:var(--accent)">${window.utils.formatCurrency(b.totalAmount || b.totalRent)}</strong>
                </div>

                ${b.pickupCode && b.pickupDetailsVisible ? `<div style="font-size:0.82rem;color:var(--text-secondary);margin-top:4px">Pickup Code: <code>${window.utils.escapeHtml(b.pickupCode)}</code></div>` : ''}
                ${b.payment ? `<div style="font-size:0.82rem;color:var(--text-secondary);margin-top:3px">Exchange: <strong>${window.utils.escapeHtml(window.utils.formatPaymentStatusLabel(b.payment.paymentStatus))}</strong></div>` : ''}
                ${b.deposit ? `<div style="font-size:0.82rem;color:var(--text-secondary);margin-top:3px">Deposit: <strong>${window.utils.escapeHtml(window.utils.formatDepositStatusLabel(b.deposit.refundStatus))}</strong></div>` : ''}
                ${b.borrowerMessage ? `<div style="margin-top:6px;font-size:0.86rem;background:var(--bg-secondary);padding:8px 10px;border-radius:8px">"${window.utils.escapeHtml(b.borrowerMessage)}"</div>` : ''}

                ${waitingBorrowerReport ? `
                  <div class="alert" style="margin:10px 0 0;padding:8px 12px;font-size:0.83rem">
                    Approved. Waiting for borrower to settle and click <em>Report Manual Exchange</em>.
                  </div>
                ` : ''}

                ${canAcknowledge ? `
                  <div class="alert alert-warn" style="margin:10px 0 0;padding:8px 12px;font-size:0.83rem">
                    Borrower reported manual exchange${b.payment && b.payment.notes ? `: "${window.utils.escapeHtml(b.payment.notes)}"` : ''}. Acknowledge only after you have received the agreed money.
                  </div>
                ` : ''}
              </div>

              <div class="booking-actions">
                ${b.bookingStatus === 'PENDING' ? `
                  <button type="button" class="btn btn-primary btn-sm" onclick="window.ownerBookingAction(${b.bookingId}, 'approve')">Approve</button>
                  <button type="button" class="btn btn-secondary btn-sm" onclick="window.ownerBookingAction(${b.bookingId}, 'reject')">Reject</button>
                ` : ''}
                ${canAcknowledge ? `
                  <button type="button" class="btn btn-primary btn-sm" onclick="window.acknowledgeManualReceipt(${b.bookingId})">Acknowledge Receipt</button>
                ` : ''}
                ${canVerifyPickup ? `
                  <button type="button" class="btn btn-primary btn-sm" onclick="window.openPickupModal(${b.bookingId})">Verify Pickup</button>
                ` : ''}
                ${canVerifyReturn ? `
                  <button type="button" class="btn btn-primary btn-sm" onclick="window.openVerifyReturnModal(${b.bookingId})">Inspect Return</button>
                ` : ''}
                ${canComplete ? `
                  <button type="button" class="btn btn-mint btn-sm" onclick="window.ownerBookingAction(${b.bookingId}, 'complete')">Mark Completed</button>
                ` : ''}
                ${b.bookingStatus === 'COMPLETED' && !b.reviewedByCurrentUser ? `
                  <a href="reviews.html?bookingId=${b.bookingId}&userId=${b.borrower.userId}" class="btn btn-mint btn-sm">Review Borrower</a>
                ` : ''}
                <button type="button" class="btn btn-outline btn-sm" onclick="window.messageBorrower(${b.productId}, ${b.bookingId})">
                  <i data-lucide="message-circle" style="width:14px;height:14px"></i> Message
                </button>
                ${canDispute ? `<a href="disputes.html?bookingId=${b.bookingId}" class="btn btn-outline btn-sm">Dispute</a>` : ''}
                <button type="button" class="btn btn-outline btn-sm" onclick="window.viewBookingModal(${b.bookingId})">Details</button>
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

  window.ownerBookingAction = async (bookingId, action) => {
    const confirmMsgs = {
      reject: 'Reject this booking request?',
      complete: 'Mark this rental as completed? Any pending manual deposit settlement remains tracked separately.'
    };
    if (confirmMsgs[action] && !confirm(confirmMsgs[action])) return;
    try {
      await window.api.patch(`/bookings/${bookingId}/${action}`);
      const label = action === 'approve' ? 'approved' : (action === 'reject' ? 'rejected' : 'completed');
      window.utils.showToast(`Booking ${label} successfully`);
      loadRequests();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  window.acknowledgeManualReceipt = async (bookingId) => {
    if (!confirm('Confirm that you have personally received the agreed manual rental and security deposit exchange?')) return;
    try {
      await window.api.post(`/bookings/${bookingId}/confirm-receipt`);
      window.utils.showToast('Manual exchange acknowledged! Booking is now CONFIRMED.');
      loadRequests();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  window.openPickupModal = (bookingId) => {
    const b = loadedMap[bookingId];
    if (!b) return;
    modalTitle.textContent = `Verify Pickup Handover (#${bookingId})`;
    modalBody.innerHTML = `
      <div class="card-muted" style="margin-bottom:14px">
        <strong>${window.utils.escapeHtml(b.productTitle)}</strong>
        <div style="font-size:0.85rem;color:var(--text-secondary);margin-top:4px">
          Borrower: ${window.utils.escapeHtml(b.borrower.fullName)} • Pickup Code: <code>${window.utils.escapeHtml(b.pickupCode || 'N/A')}</code>
        </div>
      </div>
      <form id="pickup-verify-form">
        <div class="form-group">
          <label class="form-label" for="pickup-notes">Pickup Condition Notes *</label>
          <textarea class="form-textarea" id="pickup-notes" required placeholder="e.g., Item handed over in clean working condition with charger and carry case."></textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block" id="pickup-submit-btn">Verify Pickup & Start Rental</button>
      </form>
    `;
    modal.classList.add('open');

    document.getElementById('pickup-verify-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const btn = document.getElementById('pickup-submit-btn');
      const notes = document.getElementById('pickup-notes').value.trim();
      if (!notes) return;
      btn.disabled = true;
      try {
        await window.api.post(`/bookings/${bookingId}/pickup`, { conditionNotes: notes });
        modal.classList.remove('open');
        window.utils.showToast('Pickup verified! Rental is now ACTIVE.');
        loadRequests();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
        btn.disabled = false;
      }
    });
  };

  window.openVerifyReturnModal = (bookingId) => {
    const b = loadedMap[bookingId];
    if (!b) return;
    const maxDep = Number(b.securityDeposit || 0);
    modalTitle.textContent = `Inspect Returned Item (#${bookingId})`;
    modalBody.innerHTML = `
      <div class="alert alert-mint" style="font-size:0.84rem">
        Inspect the item with <strong>${window.utils.escapeHtml(b.borrower.fullName)}</strong>. Any deduction proposed here is recorded in the manual deposit ledger—BorrowBox never transfers funds automatically.
      </div>
      <form id="return-verify-form">
        <div class="form-group">
          <label class="form-label" for="ret-notes">Return Inspection Notes *</label>
          <textarea class="form-textarea" id="ret-notes" required placeholder="e.g., Returned on time, all accessories present, no scratches."></textarea>
        </div>
        <div class="form-group">
          <label class="checkbox-label">
            <input type="checkbox" id="ret-damage"> Damage or missing accessory found
          </label>
        </div>
        <div class="form-group" id="ret-deduction-wrap" style="display:none">
          <label class="form-label" for="ret-deduction">Proposed Deduction Amount (₹, max ${window.utils.formatCurrency(maxDep)})</label>
          <input class="form-control" id="ret-deduction" type="number" min="0" max="${maxDep}" step="0.01" value="0">
        </div>
        <button type="submit" class="btn btn-primary btn-block" id="ret-submit-btn">Record Return Inspection</button>
      </form>
    `;
    modal.classList.add('open');

    const dmgChk = document.getElementById('ret-damage');
    const dedWrap = document.getElementById('ret-deduction-wrap');
    dmgChk.addEventListener('change', () => {
      dedWrap.style.display = dmgChk.checked ? 'block' : 'none';
      if (!dmgChk.checked) document.getElementById('ret-deduction').value = '0';
    });

    document.getElementById('return-verify-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const btn = document.getElementById('ret-submit-btn');
      const notes = document.getElementById('ret-notes').value.trim();
      const damageFound = dmgChk.checked;
      const deductionAmount = damageFound ? Number(document.getElementById('ret-deduction').value || 0) : 0;
      if (deductionAmount < 0 || deductionAmount > maxDep) {
        window.utils.showToast(`Deduction must be between ₹0 and ${window.utils.formatCurrency(maxDep)}`, 'error');
        return;
      }
      btn.disabled = true;
      try {
        await window.api.post(`/bookings/${bookingId}/verify-return`, {
          conditionNotes: notes,
          damageFound,
          deductionAmount
        });
        modal.classList.remove('open');
        window.utils.showToast('Return inspected! Manual deposit settlement is pending.');
        loadRequests();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
        btn.disabled = false;
      }
    });
  };

  window.messageBorrower = async (productId, bookingId) => {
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

  window.viewBookingModal = (bookingId) => {
    const b = loadedMap[bookingId];
    if (!b) return;
    modalTitle.textContent = `Booking #${b.bookingId} Details`;
    modalBody.innerHTML = `
      <div class="card-muted" style="margin-bottom:14px">
        <strong>${window.utils.escapeHtml(b.productTitle)}</strong>
        <div style="margin-top:4px;font-size:0.88rem;color:var(--text-secondary)">${window.utils.escapeHtml(b.productArea)}, ${window.utils.escapeHtml(b.productCity)}</div>
      </div>
      <div class="summary-row"><span>Status</span>${window.utils.statusBadge(b.bookingStatus)}</div>
      <div class="summary-row"><span>Borrower</span><strong>${window.utils.escapeHtml(b.borrower.fullName)}${b.pickupDetailsVisible && b.borrower.mobileNumber ? ' (' + window.utils.escapeHtml(b.borrower.mobileNumber) + ')' : ''}</strong></div>
      <div class="summary-row"><span>Dates</span><strong>${b.startDate} to ${b.endDate} (${b.rentalDays} days)</strong></div>
      <div class="summary-row"><span>Rental Subtotal</span><strong>${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong></div>
      <div class="summary-row"><span>Security Deposit</span><strong>${window.utils.formatCurrency(b.securityDeposit)}</strong></div>
      <div class="summary-row"><span>Total Agreed Exchange</span><strong>${window.utils.formatCurrency(b.totalAmount || b.totalRent)}</strong></div>
      ${b.payment ? `
        <div class="card-muted" style="margin-top:12px">
          <strong>Manual Exchange Ledger</strong>
          <div class="summary-row"><span>Status</span>${window.utils.statusBadge(b.payment.paymentStatus)}</div>
          <div style="font-size:0.84rem;color:var(--text-secondary)">${window.utils.escapeHtml(window.utils.formatPaymentStatusLabel(b.payment.paymentStatus))}</div>
        </div>
      ` : ''}
      ${b.deposit ? `
        <div class="card-muted" style="margin-top:10px">
          <strong>Deposit Ledger</strong>
          <div class="summary-row"><span>Status</span>${window.utils.statusBadge(b.deposit.refundStatus)}</div>
          <div style="font-size:0.84rem;color:var(--text-secondary)">${window.utils.escapeHtml(b.deposit.reason || window.utils.formatDepositStatusLabel(b.deposit.refundStatus))}</div>
        </div>
      ` : ''}
      ${b.pickupReport ? `<div class="card-muted" style="margin-top:10px"><strong>Pickup Report</strong><div style="font-size:0.84rem;margin-top:4px">${window.utils.escapeHtml(b.pickupReport.conditionNotes)}</div></div>` : ''}
      ${b.returnReport ? `<div class="card-muted" style="margin-top:10px"><strong>Return Report</strong><div style="font-size:0.84rem;margin-top:4px">${window.utils.escapeHtml(b.returnReport.conditionNotes)}</div></div>` : ''}
      ${b.statusHistory && b.statusHistory.length ? `
        <div style="margin-top:12px">
          <strong>Timeline</strong>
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
      <div style="margin-top:16px;display:flex;justify-content:flex-end;gap:10px;flex-wrap:wrap">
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
