document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  // Separate Owner & Borrower experiences: Owners manage requests on booking-requests.html
  if (window.auth.getActiveRole() === 'OWNER') {
    window.location.href = 'booking-requests.html';
    return;
  }
  localStorage.setItem('bb_active_role', 'BORROWER');
  await window.navbar.render('my-bookings');

  let currentStatus = '';
  const listEl = document.getElementById('my-bookings-list');
  const modal = document.getElementById('booking-action-modal');
  const modalTitle = document.getElementById('booking-modal-title');
  const modalBody = document.getElementById('booking-modal-body');
  const ledgerWrap = document.getElementById('borrower-ledger-section');
  const toggleLedgerBtn = document.getElementById('toggle-ledger-btn');
  let bookingsMap = {};

  document.getElementById('close-booking-modal').addEventListener('click', () => modal.classList.remove('open'));
  modal.addEventListener('click', (e) => { if (e.target === modal) modal.classList.remove('open'); });

  function todayStr() {
    return new Date().toISOString().split('T')[0];
  }

  toggleLedgerBtn.addEventListener('click', async () => {
    if (ledgerWrap.style.display === 'block') {
      ledgerWrap.style.display = 'none';
      return;
    }
    ledgerWrap.style.display = 'block';
    ledgerWrap.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading ledger...</span></div>';
    try {
      const [payments, deposits] = await Promise.all([
        window.api.get('/bookings/payments'),
        window.api.get('/bookings/deposits')
      ]);
      ledgerWrap.innerHTML = `
        <div class="grid-2">
          <div class="card">
            <h3 style="margin:0 0 10px">Manual Rental Exchange Ledger</h3>
            ${(payments || []).length ? payments.map((p) => `
              <div style="padding:10px 0;border-bottom:1px solid var(--border);font-size:0.86rem">
                <div style="display:flex;justify-content:space-between;align-items:center">
                  <strong>#${p.bookingId} &bull; ${window.utils.escapeHtml(p.itemTitle)}</strong>
                  ${window.utils.statusBadge(p.paymentStatus)}
                </div>
                <div style="color:var(--text-secondary);margin-top:3px">
                  Amount: <strong>${window.utils.formatCurrency(p.totalAmount)}</strong> &bull; Ref: ${window.utils.escapeHtml(p.transactionReference)}
                </div>
              </div>
            `).join('') : '<p style="color:var(--text-secondary);margin:0">No manual exchange records yet.</p>'}
          </div>
          <div class="card">
            <h3 style="margin:0 0 10px">Security Deposit Ledger</h3>
            ${(deposits || []).length ? deposits.map((d) => `
              <div style="padding:10px 0;border-bottom:1px solid var(--border);font-size:0.86rem">
                <div style="display:flex;justify-content:space-between;align-items:center">
                  <strong>#${d.bookingId} &bull; ${window.utils.escapeHtml(d.itemTitle)}</strong>
                  ${window.utils.statusBadge(d.refundStatus)}
                </div>
                <div style="color:var(--text-secondary);margin-top:3px">
                  Deposit: <strong>${window.utils.formatCurrency(d.depositAmount)}</strong> &bull;
                  Owner: ${d.ownerConfirmed ? 'Confirmed' : 'Pending'} &bull; Borrower: ${d.borrowerConfirmed ? 'Confirmed' : 'Pending'}
                </div>
              </div>
            `).join('') : '<p style="color:var(--text-secondary);margin:0">No deposit records yet.</p>'}
          </div>
        </div>
      `;
    } catch (err) {
      ledgerWrap.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  });

  async function loadBookings() {
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading your bookings...</span></div>';
    try {
      const qs = currentStatus ? `?status=${currentStatus}&size=40` : '?size=40';
      const data = await window.api.get('/bookings/my-requests' + qs);
      const items = (data && data.items) || [];
      bookingsMap = {};
      items.forEach((b) => { bookingsMap[b.bookingId] = b; });

      if (!items.length) {
        listEl.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="calendar" style="width:26px;height:26px"></i></div>
            <h3>No bookings found</h3>
            <p>Browse available gear nearby and send a booking request.</p>
            <a href="home.html" class="btn btn-primary btn-sm">Explore Marketplace</a>
          </div>
        `;
      } else {
        listEl.innerHTML = items.map((b) => {
          const thumb = b.productImageUrl
            ? window.api.resolveAssetUrl(b.productImageUrl)
            : window.utils.getProductFallbackImage({ title: b.productTitle });
          const pStatus = b.payment ? b.payment.paymentStatus : null;
          const dStatus = b.deposit ? b.deposit.refundStatus : null;
          const canCancel = b.bookingStatus === 'PENDING'
            || (b.bookingStatus === 'APPROVED' && pStatus === 'PENDING');
          const needsExchangeReport = b.bookingStatus === 'APPROVED' && pStatus === 'PENDING';
          const awaitOwnerAck = b.bookingStatus === 'APPROVED' && pStatus === 'BORROWER_REPORTED';
          const canConfirmPickup = (b.bookingStatus === 'CONFIRMED' || b.bookingStatus === 'ACTIVE')
            && (!b.pickupReport || !b.pickupReport.borrowerConfirmed);
          const canRequestReturn = b.bookingStatus === 'ACTIVE';
          const canConfirmReturn = b.bookingStatus === 'RETURNED'
            && b.returnReport && !b.returnReport.borrowerConfirmed;
          const canConfirmDeposit = b.bookingStatus === 'RETURNED'
            && b.deposit && Number(b.deposit.depositAmount || 0) > 0 && !b.deposit.borrowerConfirmed;

          return `
            <div class="booking-card">
              <img class="booking-thumb" src="${window.utils.escapeHtml(thumb)}" alt="">
              <div>
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
                  <a href="product-details.html?id=${b.productId}">
                    <strong>#${b.bookingId} &bull; ${window.utils.escapeHtml(b.productTitle)}</strong>
                  </a>
                  ${window.utils.statusBadge(b.bookingStatus)}
                  ${pStatus ? window.utils.statusBadge(pStatus) : ''}
                  ${dStatus ? window.utils.statusBadge(dStatus) : ''}
                </div>
                ${window.utils.renderBookingStepper(b.bookingStatus)}
                <div style="font-size:0.87rem;color:var(--text-secondary);margin-top:6px">
                  Owner: <strong>${window.utils.escapeHtml(b.owner.fullName)}</strong> &bull;
                  ${b.startDate} &rarr; ${b.endDate} (${b.rentalDays} day${b.rentalDays === 1 ? '' : 's'})
                </div>
                <div style="font-size:0.87rem;margin-top:4px">
                  Rent: <strong style="color:var(--accent)">${window.utils.formatCurrency(b.rentalAmount || b.totalRent)}</strong>
                  &bull; Deposit: <strong>${window.utils.formatCurrency(b.securityDeposit)}</strong>
                  &bull; Total Exchange: <strong>${window.utils.formatCurrency(b.totalAmount)}</strong>
                </div>
                <div style="font-size:0.83rem;color:var(--text-secondary);margin-top:4px">
                  Pickup Location: <strong>${window.utils.escapeHtml(b.pickupAddress || (b.productArea + ', ' + b.productCity))}</strong>
                  ${b.pickupDetailsVisible && b.pickupCode ? ` &bull; Code: <code>${window.utils.escapeHtml(b.pickupCode)}</code>` : ''}
                </div>

                ${awaitOwnerAck ? `
                  <div class="alert alert-mint" style="margin-top:8px;margin-bottom:0;font-size:0.83rem">
                    You reported the manual exchange. Waiting for owner acknowledgement.
                  </div>
                ` : ''}

                ${b.bookingStatus === 'RETURNED' ? `
                  <div class="alert" style="margin-top:8px;margin-bottom:0;font-size:0.83rem">
                    Return inspected. Proposed Refund: <strong>${window.utils.formatCurrency(b.deposit && b.deposit.proposedRefundAmount != null ? b.deposit.proposedRefundAmount : b.securityDeposit)}</strong>
                    (Deduction: <strong>${window.utils.formatCurrency(b.deposit && b.deposit.proposedDeductionAmount != null ? b.deposit.proposedDeductionAmount : 0)}</strong>).
                  </div>
                ` : ''}
              </div>
              <div class="booking-actions">
                ${needsExchangeReport ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.openReportExchangeModal(${b.bookingId})">Report Manual Exchange</button>` : ''}
                ${canConfirmPickup ? `<button type="button" class="btn btn-mint btn-sm" onclick="window.openBorrowerPickupModal(${b.bookingId})">Confirm Pickup Handover</button>` : ''}
                ${canRequestReturn ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.openRequestReturnModal(${b.bookingId})">Request Return</button>` : ''}
                ${canConfirmReturn ? `<button type="button" class="btn btn-outline btn-sm" onclick="window.confirmReturnByBorrower(${b.bookingId})">Confirm Return Inspection</button>` : ''}
                ${canConfirmDeposit ? `<button type="button" class="btn btn-primary btn-sm" onclick="window.openBorrowerDepositModal(${b.bookingId})">Confirm Deposit Settlement</button>` : ''}
                ${canCancel ? `<button type="button" class="btn btn-secondary btn-sm" onclick="window.cancelBorrowerBooking(${b.bookingId})">Cancel</button>` : ''}
                ${['ACTIVE', 'RETURN_REQUESTED', 'RETURNED', 'COMPLETED'].includes(b.bookingStatus) ? `<a href="disputes.html?bookingId=${b.bookingId}" class="btn btn-secondary btn-sm">Raise Dispute</a>` : ''}
                ${b.bookingStatus === 'COMPLETED' && !b.reviewedByCurrentUser ? `<button type="button" class="btn btn-mint btn-sm" onclick="window.openReviewModal(${b.bookingId})">Leave Review</button>` : ''}
                <button type="button" class="btn btn-outline btn-sm" onclick="window.openBorrowerDetail(${b.bookingId})">Details</button>
                <button type="button" class="btn btn-outline btn-sm" onclick="window.messageOwnerFromBooking(${b.productId}, ${b.bookingId})">Chat</button>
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

  // Stage 3: Report Manual Exchange Modal (with explicit warning)
  window.openReportExchangeModal = (bookingId) => {
    const b = bookingsMap[bookingId];
    if (!b) return;
    modalTitle.textContent = `Report Manual Exchange — Booking #${bookingId}`;
    modalBody.innerHTML = `
      <div class="alert alert-error" style="margin-bottom:14px">
        <strong>Only report an exchange after it has actually taken place.</strong>
      </div>
      <form id="report-exchange-form">
        <div class="form-group">
          <label class="form-label" for="ex-amount">Amount Reported (₹) *</label>
          <input class="form-control" id="ex-amount" type="number" step="0.01" min="0" required value="${b.totalAmount}">
        </div>
        <div class="grid-2" style="gap:10px">
          <div class="form-group">
            <label class="form-label" for="ex-date">Exchange Date *</label>
            <input class="form-control" id="ex-date" type="date" required value="${todayStr()}">
          </div>
          <div class="form-group">
            <label class="form-label" for="ex-time">Exchange Time *</label>
            <input class="form-control" id="ex-time" type="text" required value="10:30 AM" placeholder="e.g. 10:30 AM">
          </div>
        </div>
        <div class="form-group">
          <label class="form-label" for="ex-location">Exchange Location *</label>
          <input class="form-control" id="ex-location" type="text" required value="${window.utils.escapeHtml(b.pickupAddress || (b.productArea + ', ' + b.productCity))}">
        </div>
        <div class="form-group">
          <label class="form-label" for="ex-type">Exchange Method *</label>
          <select class="form-select" id="ex-type">
            <option value="CASH_IN_PERSON">Cash in person</option>
            <option value="DIRECT_UPI_IN_PERSON">Direct UPI between members in person</option>
            <option value="CASH_AND_UPI_SPLIT">Cash + direct transfer split</option>
          </select>
        </div>
        <div class="form-group">
          <label class="form-label" for="ex-notes">Exchange Details / Notes</label>
          <textarea class="form-textarea" id="ex-notes" placeholder="Settled rental + refundable security deposit directly with owner..."></textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block" id="ex-submit-btn">Report Manual Exchange</button>
      </form>
    `;
    modal.classList.add('open');

    document.getElementById('report-exchange-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const btn = document.getElementById('ex-submit-btn');
      btn.disabled = true;
      btn.textContent = 'Reporting...';
      try {
        await window.api.post(`/bookings/${bookingId}/confirm`, {
          amountReported: Number(document.getElementById('ex-amount').value),
          exchangeDate: document.getElementById('ex-date').value,
          exchangeTime: document.getElementById('ex-time').value.trim(),
          exchangeLocation: document.getElementById('ex-location').value.trim(),
          exchangeType: document.getElementById('ex-type').value,
          notes: document.getElementById('ex-notes').value.trim() || null
        });
        window.utils.showToast('Manual exchange reported! Waiting for owner acknowledgement.');
        modal.classList.remove('open');
        await loadBookings();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
        btn.disabled = false;
        btn.textContent = 'Report Manual Exchange';
      }
    });
  };

  // Stage 6: Borrower Pickup Confirmation
  window.openBorrowerPickupModal = (bookingId) => {
    const b = bookingsMap[bookingId];
    modalTitle.textContent = `Confirm Pickup Handover — Booking #${bookingId}`;
    modalBody.innerHTML = `
      <form id="b-pickup-form">
        <div class="grid-2" style="gap:10px">
          <div class="form-group">
            <label class="form-label" for="bp-date">Pickup Date *</label>
            <input class="form-control" id="bp-date" type="date" required value="${todayStr()}">
          </div>
          <div class="form-group">
            <label class="form-label" for="bp-time">Pickup Time *</label>
            <input class="form-control" id="bp-time" type="text" required value="11:00 AM">
          </div>
        </div>
        <div class="form-group">
          <label class="form-label" for="bp-location">Actual Meeting Location *</label>
          <input class="form-control" id="bp-location" type="text" required value="${window.utils.escapeHtml(b ? (b.pickupAddress || (b.productArea + ', ' + b.productCity)) : '')}">
        </div>
        <div class="form-group">
          <label class="form-label" for="bp-code">Pickup Code Verification</label>
          <input class="form-control" id="bp-code" type="text" value="${window.utils.escapeHtml(b && b.pickupCode ? b.pickupCode : '')}" placeholder="BB-0001">
        </div>
        <div class="form-group">
          <label class="form-label" for="bp-notes">Pickup Notes</label>
          <textarea class="form-textarea" id="bp-notes" placeholder="Received item in working condition at meetup..."></textarea>
        </div>
        <button type="submit" class="btn btn-mint btn-block">Confirm Pickup Handover</button>
      </form>
    `;
    modal.classList.add('open');

    document.getElementById('b-pickup-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await window.api.post(`/bookings/${bookingId}/pickup/confirm`, {
          pickupDate: document.getElementById('bp-date').value,
          pickupTime: document.getElementById('bp-time').value.trim(),
          meetingLocation: document.getElementById('bp-location').value.trim(),
          pickupCode: document.getElementById('bp-code').value.trim() || null,
          notes: document.getElementById('bp-notes').value.trim() || null
        });
        window.utils.showToast('Pickup handover confirmed!');
        modal.classList.remove('open');
        await loadBookings();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
      }
    });
  };

  // Stage 7: Request Return Modal
  window.openRequestReturnModal = (bookingId) => {
    const b = bookingsMap[bookingId];
    modalTitle.textContent = `Request Return — Booking #${bookingId}`;
    modalBody.innerHTML = `
      <form id="req-return-form">
        <div class="grid-2" style="gap:10px">
          <div class="form-group">
            <label class="form-label" for="rr-date">Proposed Return Date *</label>
            <input class="form-control" id="rr-date" type="date" required value="${todayStr()}">
          </div>
          <div class="form-group">
            <label class="form-label" for="rr-time">Proposed Return Time *</label>
            <input class="form-control" id="rr-time" type="text" required value="05:30 PM">
          </div>
        </div>
        <div class="form-group">
          <label class="form-label" for="rr-location">Proposed Return Location *</label>
          <input class="form-control" id="rr-location" type="text" required value="${window.utils.escapeHtml(b ? (b.pickupAddress || (b.productArea + ', ' + b.productCity)) : '')}">
        </div>
        <div class="form-group">
          <label class="form-label" for="rr-notes">Handover Arrangement Notes</label>
          <textarea class="form-textarea" id="rr-notes" placeholder="Ready to meet at the pickup landmark for return inspection..."></textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block">Request Return</button>
      </form>
    `;
    modal.classList.add('open');

    document.getElementById('req-return-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await window.api.post(`/bookings/${bookingId}/request-return`, {
          proposedReturnDate: document.getElementById('rr-date').value,
          proposedReturnTime: document.getElementById('rr-time').value.trim(),
          proposedReturnLocation: document.getElementById('rr-location').value.trim(),
          notes: document.getElementById('rr-notes').value.trim() || null
        });
        window.utils.showToast('Return request sent to owner.');
        modal.classList.remove('open');
        await loadBookings();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
      }
    });
  };

  window.confirmReturnByBorrower = async (bookingId) => {
    try {
      await window.api.post(`/bookings/${bookingId}/return/confirm`);
      window.utils.showToast('Return inspection acknowledged.');
      await loadBookings();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  // Stage 9: Borrower Deposit Settlement Confirmation Modal
  window.openBorrowerDepositModal = (bookingId) => {
    const b = bookingsMap[bookingId];
    if (!b || !b.deposit) return;
    const d = b.deposit;
    const totalDep = Number(d.depositAmount || 0);
    const propDed = Number(d.proposedDeductionAmount || 0);
    const propRef = Number(d.proposedRefundAmount != null ? d.proposedRefundAmount : (totalDep - propDed));
    modalTitle.textContent = `Confirm Deposit Settlement — Booking #${bookingId}`;
    modalBody.innerHTML = `
      <div class="card-muted" style="margin-bottom:14px;font-size:0.86rem">
        <div><strong>Original Deposit:</strong> ${window.utils.formatCurrency(totalDep)}</div>
        <div><strong>Proposed Refund:</strong> ${window.utils.formatCurrency(propRef)} &bull; <strong>Proposed Deduction:</strong> ${window.utils.formatCurrency(propDed)}</div>
        <div><strong>Owner Confirmed:</strong> ${d.ownerConfirmed ? 'Yes' : 'Not yet'}</div>
      </div>
      <form id="borrower-deposit-form">
        <div class="form-group">
          <label class="form-label" for="bd-outcome">Confirm Outcome *</label>
          <select class="form-select" id="bd-outcome">
            <option value="${propDed > 0 ? 'PARTIAL_REFUND' : 'FULL_REFUND'}">Confirm Agreed Manual Refund (${window.utils.formatCurrency(propRef)})</option>
            <option value="DISPUTED">Dispute Deduction / Raise Deposit Dispute</option>
          </select>
        </div>
        <div class="grid-2" style="gap:10px">
          <div class="form-group">
            <label class="form-label" for="bd-date">Settlement Date *</label>
            <input class="form-control" id="bd-date" type="date" required value="${d.settlementDate || todayStr()}">
          </div>
          <div class="form-group">
            <label class="form-label" for="bd-time">Settlement Time</label>
            <input class="form-control" id="bd-time" type="text" value="${window.utils.escapeHtml(d.settlementTime || '05:50 PM')}">
          </div>
        </div>
        <div class="form-group">
          <label class="form-label" for="bd-location">Settlement Location</label>
          <input class="form-control" id="bd-location" type="text" value="${window.utils.escapeHtml(d.settlementLocation || b.pickupAddress || '')}">
        </div>
        <div class="form-group">
          <label class="form-label" for="bd-reason">Confirmation Notes</label>
          <textarea class="form-textarea" id="bd-reason" placeholder="Received security deposit refund in person..."></textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block">Confirm Deposit Settlement</button>
      </form>
    `;
    modal.classList.add('open');

    document.getElementById('borrower-deposit-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await window.api.post(`/bookings/${bookingId}/deposit/settle`, {
          settlementOutcome: document.getElementById('bd-outcome').value,
          deductionAmount: propDed,
          settlementDate: document.getElementById('bd-date').value,
          settlementTime: document.getElementById('bd-time').value.trim() || null,
          settlementLocation: document.getElementById('bd-location').value.trim() || null,
          reason: document.getElementById('bd-reason').value.trim() || null
        });
        window.utils.showToast('Borrower deposit settlement confirmation recorded.');
        modal.classList.remove('open');
        await loadBookings();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
      }
    });
  };

  window.cancelBorrowerBooking = async (bookingId) => {
    try {
      await window.api.patch(`/bookings/${bookingId}/cancel`);
      window.utils.showToast('Booking cancelled');
      await loadBookings();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  window.openReviewModal = (bookingId) => {
    const b = bookingsMap[bookingId];
    modalTitle.textContent = `Review ${b ? b.productTitle : 'Rental'}`;
    modalBody.innerHTML = `
      <form id="review-submit-form">
        <div class="form-group">
          <label class="form-label" for="rev-rating">Rating *</label>
          <select class="form-select" id="rev-rating" required>
            <option value="5">★★★★★ (5 — Excellent)</option>
            <option value="4">★★★★☆ (4 — Very Good)</option>
            <option value="3">★★★☆☆ (3 — Good)</option>
            <option value="2">★★☆☆☆ (2 — Fair)</option>
            <option value="1">★☆☆☆☆ (1 — Poor)</option>
          </select>
        </div>
        <div class="form-group">
          <label class="form-label" for="rev-comment">Review Comment</label>
          <textarea class="form-textarea" id="rev-comment" placeholder="Share your experience with the item condition and owner meetup..."></textarea>
        </div>
        <button type="submit" class="btn btn-primary btn-block">Submit Review</button>
      </form>
    `;
    modal.classList.add('open');

    document.getElementById('review-submit-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await window.api.post('/reviews', {
          bookingId,
          rating: Number(document.getElementById('rev-rating').value),
          comment: document.getElementById('rev-comment').value.trim() || null
        });
        window.utils.showToast('Thank you for your review!');
        modal.classList.remove('open');
        await loadBookings();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
      }
    });
  };

  window.openBorrowerDetail = (bookingId) => {
    const b = bookingsMap[bookingId];
    if (!b) return;
    const p = b.payment || {};
    const d = b.deposit || {};
    modalTitle.textContent = `Booking #${bookingId} Details`;
    modalBody.innerHTML = `
      <div class="summary-row"><span>Product</span><strong>${window.utils.escapeHtml(b.productTitle)}</strong></div>
      <div class="summary-row"><span>Owner</span><strong>${window.utils.escapeHtml(b.owner.fullName)}</strong></div>
      <div class="summary-row"><span>Planned Rental</span><strong>${b.startDate} &rarr; ${b.endDate} (${b.rentalDays}d)</strong></div>
      <div class="summary-row"><span>Pickup Address</span><strong>${window.utils.escapeHtml(b.pickupAddress || (b.productArea + ', ' + b.productCity))}</strong></div>
      <div class="summary-row"><span>Booking Status</span>${window.utils.statusBadge(b.bookingStatus)}</div>
      ${b.payment ? `
        <div class="card-muted" style="margin-top:12px;font-size:0.84rem">
          <strong>Manual Money Exchange Ledger</strong>
          <div>Status: ${window.utils.statusBadge(p.paymentStatus)}</div>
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
          <strong>Security Deposit Settlement Ledger</strong>
          <div>Status: ${window.utils.statusBadge(d.refundStatus)}</div>
          <div>Proposed Refund: ${window.utils.formatCurrency(d.proposedRefundAmount != null ? d.proposedRefundAmount : d.refundedAmount)} &bull; Proposed Deduction: ${window.utils.formatCurrency(d.proposedDeductionAmount != null ? d.proposedDeductionAmount : d.deductedAmount)}</div>
          <div>Owner Confirmed: ${d.ownerConfirmed ? 'Yes' : 'No'} &bull; Borrower Confirmed: ${d.borrowerConfirmed ? 'Yes' : 'No'}</div>
        </div>
      ` : ''}
      ${b.statusHistory && b.statusHistory.length ? `
        <div style="margin-top:12px">
          <strong>Status &amp; Audit History</strong>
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

  window.messageOwnerFromBooking = async (itemId, bookingId) => {
    try {
      const conv = await window.api.post('/conversations', { itemId, bookingId });
      window.location.href = 'messages.html?conversationId=' + conv.conversationId;
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  document.querySelectorAll('#my-bookings-tabs .tab-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('#my-bookings-tabs .tab-btn').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      currentStatus = btn.dataset.status || '';
      loadBookings();
    });
  });

  await loadBookings();
});
