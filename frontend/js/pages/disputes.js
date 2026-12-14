document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('bookings');

  const params = new URLSearchParams(window.location.search);
  const preBookingId = params.get('bookingId');
  const bookingSelect = document.getElementById('dispute-booking-id');

  try {
    const history = await window.api.get('/bookings/history?size=50');
    const bookings = (history && history.items) || [];
    bookings.forEach((b) => {
      const opt = document.createElement('option');
      opt.value = b.bookingId;
      opt.textContent = `#${b.bookingId} — ${b.productTitle} (${b.startDate} to ${b.endDate})`;
      bookingSelect.appendChild(opt);
    });
    if (preBookingId) bookingSelect.value = preBookingId;
  } catch {
    // Non-blocking
  }

  async function loadDisputes() {
    const listEl = document.getElementById('my-disputes-list');
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading disputes...</span></div>';
    try {
      const items = await window.api.get('/disputes/my-disputes');
      if (!items || !items.length) {
        listEl.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="shield-check" style="width:26px;height:26px"></i></div>
            <h3>No disputes raised</h3>
            <p>All your rentals are smooth so far.</p>
          </div>
        `;
      } else {
        listEl.innerHTML = items.map((d) => `
          <div class="card" style="margin-bottom:12px">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
              <strong>#${d.disputeId} • ${window.utils.escapeHtml(d.productTitle)}</strong>
              ${window.utils.statusBadge(d.disputeStatus)}
            </div>
            <div style="font-weight:600;margin-top:8px">${window.utils.escapeHtml(d.reason)}</div>
            <p style="margin:6px 0;font-size:0.9rem;color:var(--text-secondary)">${window.utils.escapeHtml(d.description)}</p>
            ${d.evidenceImage ? `<a href="${window.utils.escapeHtml(window.api.resolveAssetUrl(d.evidenceImage))}" target="_blank" class="btn btn-outline btn-sm" style="margin-top:6px">View Evidence Photo</a>` : ''}
            ${d.adminRemarks ? `<div class="alert alert-mint" style="margin-top:10px;margin-bottom:0"><strong>Admin Remarks:</strong> ${window.utils.escapeHtml(d.adminRemarks)}</div>` : ''}
          </div>
        `).join('');
      }
      window.utils.renderIcons();
    } catch (err) {
      listEl.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  document.getElementById('dispute-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('dispute-submit-btn');
    btn.disabled = true;
    try {
      const fd = new FormData();
      fd.append('bookingId', bookingSelect.value);
      fd.append('reason', document.getElementById('dispute-reason').value.trim());
      fd.append('description', document.getElementById('dispute-desc').value.trim());
      const fileInput = document.getElementById('dispute-evidence');
      if (fileInput.files && fileInput.files.length) {
        fd.append('evidence', fileInput.files[0]);
      }
      await window.api.upload('/disputes', fd);
      document.getElementById('dispute-form').reset();
      window.utils.showToast('Dispute submitted for admin review');
      loadDisputes();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });

  await loadDisputes();
});
