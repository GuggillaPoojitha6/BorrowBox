document.addEventListener('DOMContentLoaded', async () => {
  await window.navbar.render('explore');

  const params = new URLSearchParams(window.location.search);
  const productId = params.get('id');
  const root = document.getElementById('product-details-root');

  if (!productId) {
    root.innerHTML = '<div class="alert alert-error">Product ID is missing.</div>';
    return;
  }

  let product = null;
  let availability = null;
  let itemReviews = [];

  try {
    [product, availability, itemReviews] = await Promise.all([
      window.api.get('/products/' + productId),
      window.api.get('/products/' + productId + '/availability'),
      window.api.get('/products/' + productId + '/reviews').catch(() => [])
    ]);
  } catch (err) {
    root.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    return;
  }

  const currentUser = window.auth.getUser();
  const isOwner = currentUser && product.owner && currentUser.userId === product.owner.userId;
  const images = product.images && product.images.length ? product.images : [];

  const favBtn = document.getElementById('detail-fav-btn');
  favBtn.style.display = 'inline-flex';
  const syncFavLabel = () => {
    favBtn.classList.toggle('btn-mint', product.favourite);
    favBtn.querySelector('span').textContent = product.favourite ? 'Saved in Favourites' : 'Save to Favourites';
  };
  syncFavLabel();
  favBtn.addEventListener('click', async () => {
    if (!window.auth.isLoggedIn()) {
      window.utils.showToast('Please sign in to save favourites', 'error');
      return;
    }
    try {
      if (product.favourite) {
        await window.api.delete('/favourites/' + product.productId);
        product.favourite = false;
      } else {
        await window.api.post('/favourites/' + product.productId);
        product.favourite = true;
      }
      syncFavLabel();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  });

  const bookedListHtml = (availability && availability.bookedRanges && availability.bookedRanges.length)
    ? `<div style="margin-top:12px;font-size:0.82rem;color:var(--text-secondary)">
         <strong>Reserved dates:</strong>
         ${availability.bookedRanges.map((r) => `<span class="badge badge-muted" style="margin:3px 4px 0 0">${r.startDate} → ${r.endDate}</span>`).join('')}
       </div>`
    : '';

  const windowsHtml = (availability && availability.ownerWindows && availability.ownerWindows.length)
    ? `<div style="margin-top:8px;font-size:0.82rem;color:var(--text-secondary)">
         <strong>Availability windows:</strong>
         ${availability.ownerWindows.map((w) =>
           `<span class="badge ${w.available ? 'badge-mint' : 'badge-dark'}" style="margin:3px 4px 0 0">${w.startDate} → ${w.endDate} (${w.available ? 'Open' : 'Blocked'})</span>`
         ).join('')}
       </div>`
    : '';

  const highlightsHtml = (product.highlightsList && product.highlightsList.length)
    ? `<div class="highlights-list">
         ${product.highlightsList.map((h) => `<span class="highlight-chip"><i data-lucide="check" style="width:14px;height:14px;color:var(--accent)"></i> ${window.utils.escapeHtml(h)}</span>`).join('')}
       </div>`
    : '';

  const reviewsHtml = (itemReviews && itemReviews.length)
    ? itemReviews.map((r) => `
        <div style="padding:12px 0;border-bottom:1px solid var(--border)">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px">
            <strong>${window.utils.escapeHtml(r.reviewerName)}</strong>
            <span class="badge badge-mint">${'★'.repeat(r.rating)} (${r.rating}/5)</span>
          </div>
          ${r.comment ? `<p style="margin:6px 0 4px;font-size:0.9rem">${window.utils.escapeHtml(r.comment)}</p>` : ''}
          <span style="font-size:0.78rem;color:var(--text-secondary)">${window.utils.formatDate(r.createdAt)}</span>
        </div>
      `).join('')
    : '<p style="margin:0;color:var(--text-secondary);font-size:0.9rem">No item reviews yet. Check owner reviews for member feedback.</p>';

  const todayStr = new Date().toISOString().split('T')[0];
  const isWeekly = product.pricingPeriod === 'WEEK' && product.weeklyRent;
  const primaryPrice = isWeekly ? product.weeklyRent : product.dailyRent;
  const primaryUnit = isWeekly ? '/ week' : '/ day';

  root.innerHTML = `
    <div class="details-layout">
      <!-- Main Left Column -->
      <div>
        <div id="product-gallery-mount"></div>

        <div style="margin-top:24px">
          <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:10px">
            <span class="badge badge-mint">${window.utils.escapeHtml(product.category.categoryName)}</span>
            <span class="badge badge-outline">${window.utils.escapeHtml(window.utils.formatCondition(product.condition))}</span>
            ${window.utils.statusBadge(product.status)}
            ${product.reviewCount > 0 ? `<span class="badge badge-outline">★ ${Number(product.averageRating || 0).toFixed(1)} (${product.reviewCount})</span>` : ''}
          </div>

          <h1 class="page-title" style="font-size:1.95rem">${window.utils.escapeHtml(product.title)}</h1>
          <div style="display:flex;align-items:center;gap:6px;color:var(--text-secondary);margin-top:8px">
            <i data-lucide="map-pin" style="width:16px;height:16px;color:var(--accent)"></i>
            <span>${window.utils.escapeHtml(product.area)}, ${window.utils.escapeHtml(product.city)}</span>
          </div>
          ${highlightsHtml}
        </div>

        <div class="card" style="margin-top:22px">
          <h3 style="margin:0 0 10px">About this item</h3>
          <p style="margin:0;white-space:pre-line;color:var(--text-dark)">${window.utils.escapeHtml(product.description)}</p>
        </div>

        <div class="card" style="margin-top:20px">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:10px">
            <h3 style="margin:0">Pickup Location</h3>
            <span class="badge ${product.exactLocationVisible ? 'badge-mint' : 'badge-outline'}">
              ${product.exactLocationVisible ? 'Exact Address Shared' : 'Approximate Area Only'}
            </span>
          </div>
          <p style="margin:0 0 12px;font-size:0.9rem;color:var(--text-secondary)">
            <i data-lucide="navigation" style="width:14px;height:14px;color:var(--accent);vertical-align:-2px"></i>
            ${window.utils.escapeHtml(product.pickupAddress || (product.area + ', ' + product.city))}
          </p>
          <div id="product-pickup-map" class="map-box map-box-sm"></div>
          <p class="form-hint" style="margin-top:8px">
            ${product.exactLocationVisible
              ? 'Pickup address is visible for your approved booking.'
              : 'Exact pickup street address is kept private until the owner approves your booking request.'}
          </p>
        </div>

        <div class="card" style="margin-top:20px">
          <h3 style="margin:0 0 14px">Listed by Owner</h3>
          <div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:14px">
            <div style="display:flex;align-items:center;gap:14px">
              ${window.utils.renderAvatar(product.owner, 52)}
              <div>
                <strong style="font-size:1.05rem">${window.utils.escapeHtml(product.owner.fullName)}</strong>
                <div style="font-size:0.86rem;color:var(--text-secondary);margin-top:2px">
                  <i data-lucide="star" style="width:14px;height:14px;color:var(--accent);vertical-align:-2px"></i>
                  <strong>${product.owner.averageRating || 0}</strong> (${product.owner.reviewCount || 0} reviews)
                  ${product.owner.city ? ' • ' + window.utils.escapeHtml(product.owner.city) : ''}
                </div>
              </div>
            </div>
            <div style="display:flex;gap:10px;flex-wrap:wrap">
              <a href="reviews.html?userId=${product.owner.userId}" class="btn btn-outline btn-sm">View Reviews</a>
              ${!isOwner ? `
                <button type="button" class="btn btn-mint btn-sm" id="contact-owner-btn">
                  <i data-lucide="message-circle" style="width:15px;height:15px"></i> Message Owner
                </button>
              ` : ''}
            </div>
          </div>
        </div>

        <div class="card" style="margin-top:20px">
          <h3 style="margin:0 0 10px">Item Reviews (${itemReviews ? itemReviews.length : 0})</h3>
          ${reviewsHtml}
        </div>

        <div class="card-muted" style="margin-top:20px">
          <div style="display:flex;align-items:flex-start;gap:12px">
            <i data-lucide="handshake" style="width:22px;height:22px;color:var(--accent);flex-shrink:0;margin-top:2px"></i>
            <div>
              <strong>Manual Person-to-Person Exchange Only</strong>
              <p style="margin:4px 0 0;font-size:0.88rem;color:var(--text-secondary)">
                BorrowBox does not process online payments or hold wallets. After the owner approves your request, you settle the rental and refundable security deposit directly in person, and both parties confirm the exchange in BorrowBox before pickup.
              </p>
            </div>
          </div>
        </div>
      </div>

      <!-- Sticky Right Column: Availability Calendar & Booking Request -->
      <aside class="sticky-booking-card">
        <div style="display:flex;justify-content:space-between;align-items:baseline;gap:8px;flex-wrap:wrap;margin-bottom:14px">
          <div>
            <div class="price-tag" style="font-size:1.45rem">${window.utils.formatCurrency(primaryPrice)} <span>${primaryUnit}</span></div>
            ${isWeekly
              ? `<div style="font-size:0.78rem;color:var(--text-secondary)">(${window.utils.formatCurrency(product.dailyRent)} / day equiv.)</div>`
              : (product.weeklyRent ? `<div style="font-size:0.78rem;color:var(--text-secondary)">Weekly rate: ${window.utils.formatCurrency(product.weeklyRent)}</div>` : '')
            }
          </div>
          <span class="badge badge-outline">Deposit: ${window.utils.formatCurrency(product.securityDeposit || 0)}</span>
        </div>

        <div id="availability-calendar-mount"></div>

        <form id="booking-form">
          <div class="grid-2" style="gap:10px">
            <div class="form-group" style="margin-bottom:12px">
              <label class="form-label" for="book-start">Check-in</label>
              <input class="form-control" id="book-start" type="date" min="${todayStr}" required>
            </div>
            <div class="form-group" style="margin-bottom:12px">
              <label class="form-label" for="book-end">Checkout</label>
              <input class="form-control" id="book-end" type="date" min="${todayStr}" required>
            </div>
          </div>

          <div id="availability-status" class="alert" style="display:none;margin-bottom:12px"></div>

          <div class="price-summary-box">
            <div class="summary-row">
              <span>Rate</span>
              <strong>${window.utils.formatCurrency(primaryPrice)} ${primaryUnit}</strong>
            </div>
            <div class="summary-row">
              <span>Rental duration</span>
              <strong id="summary-days">0 days</strong>
            </div>
            <div class="summary-row">
              <span>Rental subtotal</span>
              <strong id="summary-rental-amount">${window.utils.formatCurrency(0)}</strong>
            </div>
            <div class="summary-row" id="summary-fee-row" style="display:none">
              <span>Platform reference fee</span>
              <strong id="summary-platform-fee">${window.utils.formatCurrency(0)}</strong>
            </div>
            <div class="summary-row">
              <span>Security deposit (manual, refundable)</span>
              <strong>${window.utils.formatCurrency(product.securityDeposit || 0)}</strong>
            </div>
            <div class="summary-row total">
              <span>Total manual exchange</span>
              <span id="summary-total" style="color:var(--accent)">${window.utils.formatCurrency(product.securityDeposit || 0)}</span>
            </div>
          </div>

          <div class="form-group">
            <label class="form-label" for="borrower-msg">Message to owner (optional)</label>
            <textarea class="form-textarea" id="borrower-msg" style="min-height:74px" placeholder="Preferred meetup time or questions..."></textarea>
          </div>

          ${isOwner
            ? `<div class="alert alert-mint" style="margin-bottom:0">This is your own listing. Manage it from <a href="my-listings.html" style="color:var(--accent);font-weight:700">My Listings</a>.</div>`
            : `<button type="submit" class="btn btn-primary btn-block btn-lg" id="request-book-btn" disabled>Request to Book</button>`
          }
        </form>

        ${windowsHtml}
        ${bookedListHtml}
      </aside>
    </div>
  `;

  window.utils.renderIcons();

  // Initialize Gallery
  if (window.borrowBoxGallery) {
    window.borrowBoxGallery.init(document.getElementById('product-gallery-mount'), images, product.title);
  }

  // Initialize Pickup Map (privacy-safe: approximate circle before approval)
  if (window.borrowBoxMap && product.latitude != null && product.longitude != null) {
    window.borrowBoxMap.init('product-pickup-map', {
      latitude: product.latitude,
      longitude: product.longitude,
      readonly: true,
      approximate: !product.exactLocationVisible,
      zoom: product.exactLocationVisible ? 15 : 13,
      popupText: product.exactLocationVisible
        ? (product.pickupAddress || product.area)
        : `Approximate area: ${product.area}, ${product.city}`
    });
  } else {
    const mapBox = document.getElementById('product-pickup-map');
    if (mapBox) {
      mapBox.innerHTML = '<div class="empty-state" style="height:100%;display:flex;align-items:center;justify-content:center;padding:16px">Map preview unavailable for this area.</div>';
    }
  }

  // Live availability check via backend
  const startInput = document.getElementById('book-start');
  const endInput = document.getElementById('book-end');
  const statusEl = document.getElementById('availability-status');
  const daysEl = document.getElementById('summary-days');
  const rentalAmountEl = document.getElementById('summary-rental-amount');
  const feeRowEl = document.getElementById('summary-fee-row');
  const feeEl = document.getElementById('summary-platform-fee');
  const totalEl = document.getElementById('summary-total');
  const bookBtn = document.getElementById('request-book-btn');

  let calInstance = null;
  if (window.borrowBoxCalendar && availability) {
    calInstance = window.borrowBoxCalendar.create(
      document.getElementById('availability-calendar-mount'),
      {
        bookedRanges: availability.bookedRanges || [],
        ownerWindows: availability.ownerWindows || [],
        onSelectRange: (s, e) => {
          startInput.value = s || '';
          endInput.value = e || '';
          verifyDates();
        }
      }
    );
  }

  async function verifyDates() {
    const start = startInput.value;
    const end = endInput.value;
    if (calInstance) calInstance.setRange(start, end);

    if (!start || !end) {
      statusEl.style.display = 'none';
      daysEl.textContent = '0 days';
      rentalAmountEl.textContent = window.utils.formatCurrency(0);
      feeRowEl.style.display = 'none';
      totalEl.textContent = window.utils.formatCurrency(product.securityDeposit || 0);
      if (bookBtn) bookBtn.disabled = true;
      return;
    }

    if (end <= start) {
      statusEl.className = 'alert alert-error';
      statusEl.textContent = 'Checkout date must be at least 1 day after check-in date.';
      statusEl.style.display = 'block';
      if (bookBtn) bookBtn.disabled = true;
      return;
    }

    try {
      const check = await window.api.get(`/products/${productId}/availability/check?startDate=${start}&endDate=${end}`);
      const days = check.rentalDays || 0;
      daysEl.textContent = `${days} day${days === 1 ? '' : 's'}` + (check.pricingPeriod === 'WEEK' ? ` (${check.billingUnits} wk)` : '');
      rentalAmountEl.textContent = window.utils.formatCurrency(check.rentalAmount || check.totalRent || 0);
      const feeVal = Number(check.platformFee || 0);
      if (feeVal > 0) {
        feeRowEl.style.display = 'flex';
        feeEl.textContent = window.utils.formatCurrency(feeVal);
      } else {
        feeRowEl.style.display = 'none';
      }
      totalEl.textContent = window.utils.formatCurrency(check.totalAmount || 0);
      statusEl.className = check.available ? 'alert alert-mint' : 'alert alert-error';
      statusEl.textContent = check.reason;
      statusEl.style.display = 'block';
      if (bookBtn) bookBtn.disabled = !check.available;
    } catch (err) {
      statusEl.className = 'alert alert-error';
      statusEl.textContent = err.message;
      statusEl.style.display = 'block';
      if (bookBtn) bookBtn.disabled = true;
    }
  }

  startInput.addEventListener('change', verifyDates);
  endInput.addEventListener('change', verifyDates);

  // Contact / Message Owner modal
  const contactModal = document.getElementById('contact-modal');
  const contactBtn = document.getElementById('contact-owner-btn');
  if (contactBtn) {
    contactBtn.addEventListener('click', () => {
      if (!window.auth.isLoggedIn()) {
        window.utils.showToast('Please sign in to message the owner', 'error');
        setTimeout(() => { window.location.href = 'login.html'; }, 800);
        return;
      }
      const phoneHtml = product.owner.contactVisible && product.owner.mobileNumber
        ? `<div style="margin-bottom:10px"><strong>Mobile Number:</strong> ${window.utils.escapeHtml(product.owner.mobileNumber)}</div>`
        : `<div style="margin-bottom:10px;font-size:0.84rem;color:var(--text-secondary)">Phone number and exact address are shared only after booking approval.</div>`;

      document.getElementById('contact-modal-body').innerHTML = `
        <div style="display:flex;align-items:center;gap:14px;margin-bottom:16px">
          ${window.utils.renderAvatar(product.owner, 48)}
          <div>
            <strong>${window.utils.escapeHtml(product.owner.fullName)}</strong>
            <div style="font-size:0.85rem;color:var(--text-secondary)">${window.utils.escapeHtml(product.area)}, ${window.utils.escapeHtml(product.city)}</div>
          </div>
        </div>
        <div class="card-muted" style="margin-bottom:16px">
          ${phoneHtml}
          <div style="font-size:0.84rem;color:var(--text-secondary)">Send a direct message in BorrowBox about availability, condition, or meetup details.</div>
        </div>
        <form id="start-conv-form">
          <div class="form-group">
            <label class="form-label" for="conv-initial-msg">Your Message</label>
            <textarea class="form-textarea" id="conv-initial-msg" required placeholder="Hi ${window.utils.escapeHtml(product.owner.fullName)}, is this item available for the dates I'm looking at?"></textarea>
          </div>
          <button type="submit" class="btn btn-primary btn-block" id="send-conv-btn">Send Message</button>
        </form>
      `;
      contactModal.classList.add('open');
      window.utils.renderIcons();

      document.getElementById('start-conv-form').addEventListener('submit', async (ev) => {
        ev.preventDefault();
        const sendBtn = document.getElementById('send-conv-btn');
        const msg = document.getElementById('conv-initial-msg').value.trim();
        if (!msg) return;
        sendBtn.disabled = true;
        sendBtn.textContent = 'Sending...';
        try {
          const conv = await window.api.post('/conversations', {
            itemId: Number(productId),
            initialMessage: msg
          });
          window.utils.showToast('Message sent!');
          window.location.href = 'messages.html?conversationId=' + conv.conversationId;
        } catch (err) {
          window.utils.showToast(err.message, 'error');
          sendBtn.disabled = false;
          sendBtn.textContent = 'Send Message';
        }
      });
    });
  }
  document.getElementById('close-contact-modal').addEventListener('click', () => contactModal.classList.remove('open'));
  contactModal.addEventListener('click', (e) => { if (e.target === contactModal) contactModal.classList.remove('open'); });

  if (!isOwner) {
    document.getElementById('booking-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      if (!window.auth.isLoggedIn()) {
        window.utils.showToast('Please sign in to send a booking request', 'error');
        setTimeout(() => { window.location.href = 'login.html'; }, 800);
        return;
      }
      if (!window.auth.ensureProfileComplete()) return;
      bookBtn.disabled = true;
      bookBtn.textContent = 'Sending request...';
      try {
        await window.api.post('/bookings', {
          productId: Number(productId),
          startDate: startInput.value,
          endDate: endInput.value,
          borrowerMessage: document.getElementById('borrower-msg').value.trim() || null
        });
        window.utils.showToast('Booking request sent! The owner will review it shortly.');
        setTimeout(() => { window.location.href = 'my-bookings.html'; }, 900);
      } catch (err) {
        window.utils.showToast(err.message, 'error');
        bookBtn.disabled = false;
        bookBtn.textContent = 'Request to Book';
      }
    });
  }
});
