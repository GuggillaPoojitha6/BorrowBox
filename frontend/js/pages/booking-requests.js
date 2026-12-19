document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  localStorage.setItem('bb_active_role', 'OWNER');

  const params = new URLSearchParams(window.location.search);
  const viewMode = params.get('view') === 'rentals' ? 'rentals' : 'requests';
  await window.navbar.render(viewMode === 'rentals' ? 'my-rentals' : 'booking-requests');

  if (viewMode === 'rentals') {
    const titleEl = document.getElementById('owner-req-title');
    const subEl = document.getElementById('owner-req-subtitle');
    if (titleEl) titleEl.textContent = 'My Rentals & Handovers';
    if (subEl) subEl.textContent = 'Track active handovers, return inspections, manual deposit settlements, and completed rentals.';
  }

  let currentStatus = viewMode === 'rentals' ? 'ACTIVE' : '';
  const listEl = document.getElementById('requests-list');
  const modal = document.getElementById('req-detail-modal');
  const modalTitle = document.getElementById('req-modal-title');
  const modalBody = document.getElementById('req-detail-body');
  let bookingsMap = {};

  document.getElementById('close-req-modal').addEventListener('click', () => modal.classList.remove('open'));
  modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });

  function syncActiveTabButton() {
    document.querySelectorAll('#req-tabs .tab-btn').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.status === currentStatus);
    });
  }
  syncActiveTabButton();

  function validBookingId(raw) {
    const n = Number(raw);
    return Number.isInteger(n) && n > 0 ? n : null;
  }

  function todayStr() {
    return new Date().toISOString().split('T')[0];
  }

  async function loadRequests() {
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading bookings...</span></div>';
    try {
      const apiStatus = currentStatus === 'EXCHANGE_REPORTED' ? 'APPROVED' : currentStatus;
      const qs = apiStatus ? `?status=${encodeURIComponent(apiStatus)}&size=40` : '?size=40';
      const data = await window.api.get('/bookings/owner/requests' + qs);
      let items = (data && data.items) || [];
      if (currentStatus === 'EXCHANGE_REPORTED') {
        items = items.filter((b) => b.payment && b.payment.paymentStatus === 'BORROWER_REPORTED');
      }

      bookingsMap = {};
      items.forEach((b) => { bookingsMap[b.bookingId] = b; });

      if (!items.length) {
        listEl.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="calendar-check" style="width:26px;height:26px"></i></div>
            <h3>No ${currentStatus ? currentStatus.toLowerCase().replace(/_/g, ' ') : ''} bookings</h3>
            <p>Incoming borrower requests, reported manual exchanges, and active rentals appear here.</p>
          </div>
        `;
      } else {
        listEl.innerHTML = items.map((b) => {
          const thumb = b.productImageUrl
            ? window.api.resolveAssetUrl(b.productImageUrl)
            : window.utils.getProductFallbackImage({ title: b.productTitle });
          const pStatus = b.payment ? b.payment.paymentStatus : null;
          const dStatus = b.deposit ? b.deposit.refundStatus : null;
          const exchangeReported = b.bookingStatus === 'APPROVED' && pStatus === 'BORROWER_REPORTED';
          const canCompleteDeposit = !b.deposit
            || Number(b.deposit.depositAmount || 0) === 0
            || (b.deposit.ownerConfirmed && b.deposit.borrowerConfirmed);

          let actions = '';
          if (b.bookingStatus === 'PENDING') {
            actions = `
              <button type="button" class="btn btn-primary btn-sm" onclick="window.ownerAction(${b.bookingId}, 'accept')">Approve</button>
              <button type="button" class="btn btn-secondary btn-sm" onclick="window.ownerAction(${b.bookingId}, 'reject')">Reject</button>
            `;
          } else if (exchangeReported) {
            actions = `
              <button type="button" class="btn btn-primary btn-sm" onclick="window.openAckExchangeModal(${b.bookingId})">Confirm Money Received</button>
            `;
          } else if (b.bookingStatus === 'CONFIRMED') {
            actions = `
              <button type="button" class="btn btn-primary btn-sm" onclick="window.openPickupModal(${b.bookingId})">Verify Pickup Handover</button>
            `;
          } else if (b.bookingStatus === 'ACTIVE' || b.bookingStatus === 'RETURN_REQUESTED') {
            actions = `
              <button type="button" class="btn btn-primary btn-sm" onclick="window.openReturnModal(${b.bookingId})">Inspect &amp; Verify Return</button>
            `;
          } else if (b.bookingStatus === 'RETURNED') {
            actions = `
              ${!canCompleteDeposit || (b.deposit && (!b.deposit.ownerConfirmed || !b.deposit.borrowerConfirmed))
                ? `<button type="button" class="btn btn-mint btn-sm" onclick="window.openOwnerDepositModal(${b.bookingId})">Settle Security Deposit</button>`
                : ''}
              ${canCompleteDeposit
                ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.ownerAction(${b.bookingId}, 'complete')">Mark Completed</button>`
                : ''}
            `;
          }

          if (['ACTIVE', 'RETURN_REQUESTED', 'RETURNED'].includes(b.bookingStatus)) {
            actions += `<a href="disputes.html?bookingId=${b.bookingId}" class="btn btn-secondary btn-sm">Dispute</a>`;
          }

          return `
            <div class="booking-card">
              <img class="booking-thumb" src="${window.utils.escapeHtml(thumb)}" alt="">
              <div>
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
                  <strong>#${b.bookingId} &bull; ${window.utils.escapeHtml(b.productTitle)}</strong>
                  ${window.utils.statusBadge(b.bookingStatus)}
                  ${pStatus ? window.utils.statusBadge(pStatus) : ''}
                  ${dStatus ? window.utils.statusBadge(dStatus) : ''}
                </div>
                ${window.utils.renderBookingStepper(b.bookingStatus)}
                <div style="font-size:0.87rem;color:var(--text-secondary);margin-top:6px">
                  Borrower: <strong>${window.utils.escapeHtml(b.borrower.fullName)}</strong>
                  ${b.borrower.mobileNumber ? ` (${window.utils.escapeHtml(b.borrower.mobileNumber)})` : ''}
                  &bull; ${b.startDate} &rarr; ${b.endDate} (${b.rentalDays} day${b.rentalDays === 1 ? '' : 's'})
                </div>
                <div style="font-size:0.88rem;margin-top:4px">
                  Rental: <strong style="color:var(--accent)">${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong>
                  &bull; Deposit: <strong>${window.utils.formatCurrency(b.securityDeposit)}</strong>
                  ${b.pickupCode ? ` &bull; Pickup Code: <code>${window.utils.escapeHtml(b.pickupCode)}</code>` : ''}
                </div>

                ${exchangeReported ? `
                  <div class="alert alert-mint" style="margin-top:10px;margin-bottom:0;font-size:0.84rem">
                    <strong>Borrower has reported the manual exchange. Please verify the details and acknowledge receipt.</strong>
                    ${b.payment.amountReported != null ? `<div>Reported: <strong>${window.utils.formatCurrency(b.payment.amountReported)}</strong> &bull; ${window.utils.escapeHtml(b.payment.exchangeDate || '')} ${window.utils.escapeHtml(b.payment.exchangeTime || '')} ${b.payment.exchangeLocation ? 'at ' + window.utils.escapeHtml(b.payment.exchangeLocation) : ''}</div>` : ''}
                  </div>
                ` : ''}

                ${b.bookingStatus === 'APPROVED' && pStatus === 'PENDING' ? `
                  <div style="font-size:0.82rem;color:var(--text-secondary);margin-top:6px">
                    Approved. Waiting for borrower to complete direct manual exchange and report it before pickup unlocks.
                  </div>
                ` : ''}

                ${b.bookingStatus === 'RETURN_REQUESTED' && (b.proposedReturnDate || b.proposedReturnLocation) ? `
                  <div class="alert" style="margin-top:8px;margin-bottom:0;font-size:0.82rem">
                    Proposed return: ${window.utils.escapeHtml(b.proposedReturnDate || '')} ${window.utils.escapeHtml(b.proposedReturnTime || '')}
                    ${b.proposedReturnLocation ? ' at ' + window.utils.escapeHtml(b.proposedReturnLocation) : ''}
                  </div>
                ` : ''}

                ${b.bookingStatus === 'RETURNED' && !canCompleteDeposit ? `
                  <div class="alert" style="margin-top:8px;margin-bottom:0;font-size:0.82rem">
                    Deposit settlement status: Owner ${b.deposit && b.deposit.ownerConfirmed ? 'Confirmed' : 'Pending'} &bull; Borrower ${b.deposit && b.deposit.borrowerConfirmed ? 'Confirmed' : 'Pending'}. Both confirmations are required before completion.
                  </div>
                ` : ''}
              </div>
              <div class="booking-actions">
                ${actions}
                <button type="button" class="btn btn-outline btn-sm" onclick="window.openOwnerDetail(${b.bookingId})">Details</button>
                <button type="button" class="btn btn-outline btn-sm" onclick="window.messageBorrower(${b.productId}, ${b.bookingId})">Chat</button>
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

  window.ownerAction = async (id, action) => {
    const cleanId = validBookingId(id);
    if (!cleanId) {
      window.utils.showToast('Invalid booking ID for action.', 'error');
      return;
    }
    try {
      await window.api.patch(`/bookings/${cleanId}/${action}`);
      window.utils.showToast('Booking updated!');
      await loadRequests();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  // Stage 4: Owner "Confirm Money Received" Modal
  window.openAckExchangeModal = (bookingId) => {
    const cleanId = validBookingId(bookingId);
    const b = cleanId ? bookingsMap[cleanId] : null;
    if (!b) return;
    const p = b.payment || {};
    modalTitle.textContent = `Confirm Money Received — Booking #${cleanId}`;
    modalBody.innerHTML = `
      <div class="alert alert-mint" style="margin-bottom:14px">
        Borrower has reported the manual exchange. Please verify the details and acknowledge receipt.
      </div>
      <div class="card-muted" style="margin-bottom:14px;font-size:0.86rem">
        <div><strong>Borrower Reported Amount:</strong> ${window.utils.formatCurrency(p.amountReported != null ? p.amountReported : b.totalAmount)}</div>
        <div><strong>Date / Time:</strong> ${window.utils.escapeHtml(p.exchangeDate || 'Not specified')} ${window.utils.escapeHtml(p.exchangeTime || '')}</div>
        <div><strong>Location:</strong> ${window.utils.escapeHtml(p.exchangeLocation || 'Not specified')}</div>
        <div><strong>Exchange Type:</strong> ${window.utils.escapeHtml(p.exchangeType || 'Manual Meetup')}</div>
        ${p.notes ? `<div><strong>Borrower Notes:</strong> ${window.utils.escapeHtml(p.notes)}</div>` : ''}
      </div>
      <form id="ack-exchange-form">
        <div class="form-group">
          <label class="form-label" for="ack-amount">Confirmed Amount Received (₹) *</label>
          <input class="form-control" id="ack-amount" type="number" step="0.01" min="0" required value="${p.amountReported != null ? p.amountReported : b.totalAmount}">
        </div>
        <div class="form-group">
          <label class="form-label" for="ack-notes">Verification Notes (optional)</label>
          <textarea class="form-textarea" id="ack-notes" placeholder="Confirmed cash/direct transfer received in person..."></textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block" id="ack-submit-btn">Confirm Money Received</button>
      </form>
    `;
    modal.classList.add('open');

    document.getElementById('ack-exchange-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const btn = document.getElementById('ack-submit-btn');
      btn.disabled = true;
      btn.textContent = 'Recording acknowledgement...';
      try {
        await window.api.post(`/bookings/${bookingId}/confirm-receipt`, {
          confirmedAmount: Number(document.getElementById('ack-amount').value),
          notes: document.getElementById('ack-notes').value.trim() || null
        });
        window.utils.showToast('Money receipt confirmed. Booking is now CONFIRMED.');
        modal.classList.remove('open');
        await loadRequests();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
        btn.disabled = false;
        btn.textContent = 'Confirm Money Received';
      }
    });
  };

  // Stage 6: Verify Pickup Modal
  window.openPickupModal = (bookingId) => {
    const b = bookingsMap[bookingId];
    modalTitle.textContent = `Verify Pickup Handover — Booking #${bookingId}`;
    modalBody.innerHTML = `
      <form id="pickup-form">
        ${b && b.pickupCode ? `
          <div class="alert alert-mint">
            Pickup Verification Code: <strong>${window.utils.escapeHtml(b.pickupCode)}</strong>
          </div>
        ` : ''}
        <div class="grid-2" style="gap:10px">
          <div class="form-group">
            <label class="form-label" for="pk-date">Pickup Date *</label>
            <input class="form-control" id="pk-date" type="date" required value="${todayStr()}">
          </div>
          <div class="form-group">
            <label class="form-label" for="pk-time">Pickup Time *</label>
            <input class="form-control" id="pk-time" type="text" required value="10:30 AM" placeholder="e.g. 10:30 AM">
          </div>
        </div>
        <div class="form-group">
          <label class="form-label" for="pk-location">Actual Meeting Location *</label>
          <input class="form-control" id="pk-location" type="text" required value="${window.utils.escapeHtml(b ? (b.pickupAddress || (b.productArea + ', ' + b.productCity)) : '')}">
        </div>
        <div class="form-group">
          <label class="form-label" for="pk-code">Pickup Code Verification (optional)</label>
          <input class="form-control" id="pk-code" type="text" value="${window.utils.escapeHtml(b && b.pickupCode ? b.pickupCode : '')}" placeholder="e.g. BB-0001">
        </div>
        <div class="form-group">
          <label class="form-label" for="pk-notes">Item Condition at Handover *</label>
          <textarea class="form-textarea" id="pk-notes" required placeholder="Tested item power/lenses/accessories together at meetup; no scratches."></textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block">Verify Pickup &amp; Start Rental</button>
      </form>
    `;
    modal.classList.add('open');

    document.getElementById('pickup-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await window.api.post(`/bookings/${bookingId}/pickup`, {
          conditionNotes: document.getElementById('pk-notes').value.trim(),
          pickupDate: document.getElementById('pk-date').value,
          pickupTime: document.getElementById('pk-time').value.trim(),
          meetingLocation: document.getElementById('pk-location').value.trim(),
          pickupCode: document.getElementById('pk-code').value.trim() || null
        });
        window.utils.showToast('Pickup handover verified! Rental is now ACTIVE.');
        modal.classList.remove('open');
        await loadRequests();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
      }
    });
  };

  // Stage 8: Return Inspection Modal
  window.openReturnModal = (bookingId) => {
    const b = bookingsMap[bookingId];
    const maxDep = Number((b && b.securityDeposit) || 0);
    modalTitle.textContent = `Inspect Return — Booking #${bookingId}`;
    modalBody.innerHTML = `
      <form id="return-verify-form">
        <div class="grid-2" style="gap:10px">
          <div class="form-group">
            <label class="form-label" for="rv-date">Return Date *</label>
            <input class="form-control" id="rv-date" type="date" required value="${todayStr()}">
          </div>
          <div class="form-group">
            <label class="form-label" for="rv-time">Return Time *</label>
            <input class="form-control" id="rv-time" type="text" required value="${window.utils.escapeHtml((b && b.proposedReturnTime) || '05:30 PM')}">
          </div>
        </div>
        <div class="form-group">
          <label class="form-label" for="rv-location">Return Meeting Location *</label>
          <input class="form-control" id="rv-location" type="text" required value="${window.utils.escapeHtml((b && (b.proposedReturnLocation || b.pickupAddress)) || '')}">
        </div>
        <div class="form-group">
          <label class="form-label" for="rv-cond">Item Condition After Return *</label>
          <select class="form-select" id="rv-cond">
            <option value="BRAND_NEW">Brand New</option>
            <option value="LIKE_NEW" selected>Like New / Good</option>
            <option value="MINOR_WEAR">Minor Wear</option>
            <option value="DAMAGED">Damaged</option>
          </select>
        </div>
        <div class="form-group">
          <label class="form-label" for="rv-notes">Return Inspection Notes *</label>
          <textarea class="form-textarea" id="rv-notes" required placeholder="Inspected item and accessories upon return..."></textarea>
        </div>
        <div class="form-group">
          <label style="display:flex;align-items:center;gap:8px;cursor:pointer">
            <input type="checkbox" id="rv-damage"> Damage or missing accessory found
          </label>
        </div>
        <div class="form-group" id="rv-deduction-wrap" style="display:none">
          <label class="form-label" for="rv-deduction">Proposed Deduction (₹ max ₹${maxDep})</label>
          <input class="form-control" id="rv-deduction" type="number" min="0" max="${maxDep}" step="0.01" value="0">
        </div>
        <button type="submit" class="btn btn-primary btn-block">Confirm Return Inspection</button>
      </form>
    `;
    modal.classList.add('open');

    const dmgCb = document.getElementById('rv-damage');
    const dedWrap = document.getElementById('rv-deduction-wrap');
    dmgCb.addEventListener('change', () => {
      dedWrap.style.display = dmgCb.checked ? 'block' : 'none';
    });

    document.getElementById('return-verify-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await window.api.post(`/bookings/${bookingId}/verify-return`, {
          conditionNotes: document.getElementById('rv-notes').value.trim(),
          itemCondition: document.getElementById('rv-cond').value,
          returnDate: document.getElementById('rv-date').value,
          returnTime: document.getElementById('rv-time').value.trim(),
          returnLocation: document.getElementById('rv-location').value.trim(),
          damageFound: dmgCb.checked,
          deductionAmount: dmgCb.checked ? Number(document.getElementById('rv-deduction').value || 0) : 0
        });
        window.utils.showToast('Return verified. Now confirm manual deposit settlement with borrower.');
        modal.classList.remove('open');
        await loadRequests();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
      }
    });
  };

  // Stage 9: Owner Security Deposit Settlement Modal
  window.openOwnerDepositModal = (bookingId) => {
    const b = bookingsMap[bookingId];
    if (!b || !b.deposit) return;
    const d = b.deposit;
    const totalDep = Number(d.depositAmount || 0);
    const defaultDed = Number(d.proposedDeductionAmount || 0);
    modalTitle.textContent = `Settle Security Deposit — Booking #${bookingId}`;
    modalBody.innerHTML = `
      <div class="card-muted" style="margin-bottom:14px;font-size:0.86rem">
        <div><strong>Original Security Deposit:</strong> ${window.utils.formatCurrency(totalDep)}</div>
        <div><strong>Confirmation Status:</strong> Owner: ${d.ownerConfirmed ? 'Confirmed' : 'Pending'} &bull; Borrower: ${d.borrowerConfirmed ? 'Confirmed' : 'Pending'}</div>
      </div>
      <form id="owner-deposit-form">
        <div class="form-group">
          <label class="form-label" for="od-outcome">Settlement Outcome *</label>
          <select class="form-select" id="od-outcome">
            <option value="FULL_REFUND" ${defaultDed === 0 ? 'selected' : ''}>Full Deposit Refunded</option>
            <option value="PARTIAL_REFUND" ${defaultDed > 0 ? 'selected' : ''}>Partial Refund (Damage Deduction)</option>
            <option value="DEDUCTION">Forfeited / Full Deduction</option>
            <option value="DISPUTED">Mark Deposit Disputed</option>
          </select>
        </div>
        <div class="form-group">
          <label class="form-label" for="od-deduction">Agreed Deduction Amount (₹ max ₹${totalDep})</label>
          <input class="form-control" id="od-deduction" type="number" min="0" max="${totalDep}" step="0.01" value="${defaultDed}">
        </div>
        <div class="grid-2" style="gap:10px">
          <div class="form-group">
            <label class="form-label" for="od-date">Settlement Date *</label>
            <input class="form-control" id="od-date" type="date" required value="${d.settlementDate || todayStr()}">
          </div>
          <div class="form-group">
            <label class="form-label" for="od-time">Settlement Time</label>
            <input class="form-control" id="od-time" type="text" value="${window.utils.escapeHtml(d.settlementTime || '05:45 PM')}">
          </div>
        </div>
        <div class="form-group">
          <label class="form-label" for="od-location">Settlement Location</label>
          <input class="form-control" id="od-location" type="text" value="${window.utils.escapeHtml(d.settlementLocation || b.pickupAddress || '')}">
        </div>
        <div class="form-group">
          <label class="form-label" for="od-reason">Settlement Reason / Notes *</label>
          <textarea class="form-textarea" id="od-reason" required placeholder="Manual deposit refund/settlement details...">${window.utils.escapeHtml(d.reason || '')}</textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block">Record &amp; Confirm Deposit Settlement</button>
      </form>
    `;
    modal.classList.add('open');

    document.getElementById('owner-deposit-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await window.api.post(`/bookings/${bookingId}/deposit/settle`, {
          settlementOutcome: document.getElementById('od-outcome').value,
          deductionAmount: Number(document.getElementById('od-deduction').value || 0),
          settlementDate: document.getElementById('od-date').value,
          settlementTime: document.getElementById('od-time').value.trim() || null,
          settlementLocation: document.getElementById('od-location').value.trim() || null,
          reason: document.getElementById('od-reason').value.trim()
        });
        window.utils.showToast('Owner deposit settlement confirmation recorded.');
        modal.classList.remove('open');
        await loadRequests();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
      }
    });
  };

  window.openOwnerDetail = (bookingId) => {
    const b = bookingsMap[bookingId];
    if (!b) return;
    modalTitle.textContent = `Booking #${bookingId} Details`;
    const p = b.payment || {};
    const d = b.deposit || {};
    modalBody.innerHTML = `
      <div class="summary-row"><span>Product</span><strong>${window.utils.escapeHtml(b.productTitle)}</strong></div>
      <div class="summary-row"><span>Borrower</span><strong>${window.utils.escapeHtml(b.borrower.fullName)}</strong></div>
      <div class="summary-row"><span>Dates</span><strong>${b.startDate} &rarr; ${b.endDate} (${b.rentalDays} days)</strong></div>
      <div class="summary-row"><span>Rental Amount</span><strong>${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong></div>
      <div class="summary-row"><span>Security Deposit</span><strong>${window.utils.formatCurrency(b.securityDeposit)}</strong></div>
      <div class="summary-row"><span>Booking Status</span>${window.utils.statusBadge(b.bookingStatus)}</div>
      ${b.payment ? `
        <div class="card-muted" style="margin-top:12px;font-size:0.84rem">
          <strong>Manual Money Exchange Record</strong>
          <div style="margin-top:4px">Status: ${window.utils.statusBadge(p.paymentStatus)}</div>
          ${p.amountReported != null ? `<div>Reported: ${window.utils.formatCurrency(p.amountReported)} (${window.utils.escapeHtml(p.exchangeDate || '')} ${window.utils.escapeHtml(p.exchangeTime || '')} @ ${window.utils.escapeHtml(p.exchangeLocation || '—')})</div>` : ''}
          ${p.confirmedAmount != null ? `<div>Owner Confirmed: ${window.utils.formatCurrency(p.confirmedAmount)} (${window.utils.formatDateTime(p.acknowledgedAt)})</div>` : ''}
        </div>
      ` : ''}
      ${b.pickupReport ? `
        <div class="card-muted" style="margin-top:10px;font-size:0.84rem">
          <strong>Pickup Handover Record</strong>
          <div>${window.utils.escapeHtml(b.pickupReport.conditionNotes)}</div>
          <div>${window.utils.escapeHtml(b.pickupReport.eventDate || '')} ${window.utils.escapeHtml(b.pickupReport.eventTime || '')} @ ${window.utils.escapeHtml(b.pickupReport.eventLocation || '—')}</div>
          <div>Owner Confirmed: ${b.pickupReport.ownerConfirmed ? 'Yes' : 'No'} &bull; Borrower Confirmed: ${b.pickupReport.borrowerConfirmed ? 'Yes' : 'No'}</div>
        </div>
      ` : ''}
      ${b.returnReport ? `
        <div class="card-muted" style="margin-top:10px;font-size:0.84rem">
          <strong>Return Inspection Record</strong>
          <div>Condition: <strong>${window.utils.escapeHtml(b.returnReport.itemCondition || 'GOOD')}</strong> &bull; ${window.utils.escapeHtml(b.returnReport.conditionNotes)}</div>
          <div>${window.utils.escapeHtml(b.returnReport.eventDate || '')} ${window.utils.escapeHtml(b.returnReport.eventTime || '')} @ ${window.utils.escapeHtml(b.returnReport.eventLocation || '—')}</div>
        </div>
      ` : ''}
      ${b.deposit ? `
        <div class="card-muted" style="margin-top:10px;font-size:0.84rem">
          <strong>Security Deposit Ledger</strong>
          <div>Status: ${window.utils.statusBadge(d.refundStatus)}</div>
          <div>Proposed Refund: ${window.utils.formatCurrency(d.proposedRefundAmount != null ? d.proposedRefundAmount : d.refundedAmount)} &bull; Proposed Deduction: ${window.utils.formatCurrency(d.proposedDeductionAmount != null ? d.proposedDeductionAmount : d.deductedAmount)}</div>
          <div>Owner Confirmed: ${d.ownerConfirmed ? 'Yes' : 'No'} &bull; Borrower Confirmed: ${d.borrowerConfirmed ? 'Yes' : 'No'}</div>
        </div>
      ` : ''}
      ${b.statusHistory && b.statusHistory.length ? `
        <div style="margin-top:12px">
          <strong>Audit Timeline</strong>
          <div class="timeline-list">
            ${b.statusHistory.map((h) => `
              <div class="timeline-item">
                <div><strong>${window.utils.escapeHtml(h.toStatus)}</strong> &bull; ${window.utils.formatDateTime(h.changedAt)}</div>
                <div style="color:var(--text-secondary)">${window.utils.escapeHtml(h.changedByName || 'System')} &mdash; ${window.utils.escapeHtml(h.notes || '')}</div>
              </div>
            `).join('')}
          </div>
        </div>
      ` : ''}
    `;
    modal.classList.add('open');
  };

  window.messageBorrower = async (itemId, bookingId) => {
    try {
      const conv = await window.api.post('/conversations', { itemId, bookingId });
      window.location.href = 'messages.html?conversationId=' + conv.conversationId;
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  document.querySelectorAll('#req-tabs .tab-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#req-tabs .tab-btn').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      currentStatus = btn.dataset.status || '';
      loadRequests();
    });
  });

  await loadRequests();
});
