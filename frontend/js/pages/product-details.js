document.addEventListener('DOMContentLoaded', async () => {
  await window.navbar.render('home');

  const params = new URLSearchParams(window.location.search);
  const productId = params.get('id');
  const root = document.getElementById('product-details-root');

  if (!productId) {
    root.innerHTML = '<div class="alert alert-error">Product ID is missing.</div>';
    return;
  }

  let product = null;
  let availability = null;

  try {
    [product, availability] = await Promise.all([
      window.api.get('/products/' + productId),
      window.api.get('/products/' + productId + '/availability')
    ]);
  } catch (err) {
    root.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    return;
  }

  const currentUser = window.auth.getUser();
  const isOwner = currentUser && product.owner && currentUser.userId === product.owner.userId;

  const images = product.images && product.images.length ? product.images : [];
  const mainImgUrl = images.length ? window.api.resolveAssetUrl(images[0].imageUrl) : '';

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
         <strong>Already booked dates:</strong>
         ${availability.bookedRanges.map((r) => `<span class="badge badge-muted" style="margin:3px 4px 0 0">${r.startDate} → ${r.endDate}</span>`).join('')}
       </div>`
    : '';

  const windowsHtml = (availability && availability.ownerWindows && availability.ownerWindows.length)
    ? `<div style="margin-top:8px;font-size:0.82rem;color:var(--text-secondary)">
         <strong>Owner availability windows:</strong>
         ${availability.ownerWindows.map((w) =>
           `<span class="badge ${w.available ? 'badge-mint' : 'badge-dark'}" style="margin:3px 4px 0 0">${w.startDate} → ${w.endDate} (${w.available ? 'Open' : 'Blocked'})</span>`
         ).join('')}
       </div>`
    : '';

  const todayStr = new Date().toISOString().split('T')[0];

  root.innerHTML = `
    <div class="details-layout">
      <!-- Main Left Column -->
      <div>
        <div class="gallery-main" id="gallery-main">
          ${mainImgUrl
            ? `<img src="${window.utils.escapeHtml(mainImgUrl)}" id="main-product-img" alt="${window.utils.escapeHtml(product.title)}">`
            : `<div class="product-card-placeholder" style="height:100%"><i data-lucide="package" style="width:56px;height:56px"></i><span>No photos uploaded</span></div>`
          }
        </div>

        ${images.length > 1 ? `
          <div class="gallery-thumbs">
            ${images.map((img, idx) => `
              <button type="button" class="gallery-thumb ${idx === 0 ? 'active' : ''}" data-img="${window.utils.escapeHtml(window.api.resolveAssetUrl(img.imageUrl))}">
                <img src="${window.utils.escapeHtml(window.api.resolveAssetUrl(img.imageUrl))}" alt="Photo ${idx + 1}">
              </button>
            `).join('')}
          </div>` : ''}

        <div style="margin-top:24px">
          <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:10px">
            <span class="badge badge-mint">${window.utils.escapeHtml(product.category.categoryName)}</span>
            <span class="badge badge-outline">${window.utils.escapeHtml(window.utils.formatCondition(product.condition))}</span>
            ${window.utils.statusBadge(product.status)}
          </div>

          <h1 class="page-title" style="font-size:1.95rem">${window.utils.escapeHtml(product.title)}</h1>
          <div style="display:flex;align-items:center;gap:6px;color:var(--text-secondary);margin-top:8px">
            <i data-lucide="map-pin" style="width:16px;height:16px;color:var(--accent)"></i>
            <span>${window.utils.escapeHtml(product.area)}, ${window.utils.escapeHtml(product.city)}</span>
          </div>
        </div>

        <div class="card" style="margin-top:22px">
          <h3 style="margin:0 0 10px">About this item</h3>
          <p style="margin:0;white-space:pre-line;color:var(--text-dark)">${window.utils.escapeHtml(product.description)}</p>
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
              <button type="button" class="btn btn-mint btn-sm" id="contact-owner-btn">
                <i data-lucide="message-circle" style="width:15px;height:15px"></i> Contact Owner
              </button>
            </div>
          </div>
        </div>

        <div class="card-muted" style="margin-top:20px">
          <div style="display:flex;align-items:flex-start;gap:12px">
            <i data-lucide="handshake" style="width:22px;height:22px;color:var(--accent);flex-shrink:0;margin-top:2px"></i>
            <div>
              <strong>Direct Peer-to-Peer Meetup</strong>
              <p style="margin:4px 0 0;font-size:0.88rem;color:var(--text-secondary)">
                BorrowBox does not process online payments. Rental charges and any optional security deposit shown are settled directly between you and the owner during handover.
              </p>
            </div>
          </div>
        </div>
      </div>

      <!-- Sticky Right Column: Rental Calendar & Summary -->
      <aside class="sticky-booking-card">
        <div style="display:flex;justify-content:space-between;align-items:baseline;margin-bottom:14px">
          <div class="price-tag" style="font-size:1.45rem">${window.utils.formatCurrency(product.dailyRent)} <span>/ day</span></div>
          <span class="badge badge-outline">Deposit: ${window.utils.formatCurrency(product.securityDeposit || 0)}</span>
        </div>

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
              <span>Daily rental price</span>
              <strong>${window.utils.formatCurrency(product.dailyRent)}</strong>
            </div>
            <div class="summary-row">
              <span>Rental duration</span>
              <strong id="summary-days">0 days</strong>
            </div>
            <div class="summary-row">
              <span>Security deposit (refundable directly)</span>
              <strong>${window.utils.formatCurrency(product.securityDeposit || 0)}</strong>
            </div>
            <div class="summary-row total">
              <span>Estimated rental amount</span>
              <span id="summary-total" style="color:var(--accent)">${window.utils.formatCurrency(0)}</span>
            </div>
          </div>

          <div class="form-group">
            <label class="form-label" for="borrower-msg">Message to owner (optional)</label>
            <textarea class="form-textarea" id="borrower-msg" style="min-height:74px" placeholder="Preferred meetup time or questions..."></textarea>
          </div>

          ${isOwner
            ? `<div class="alert alert-mint" style="margin-bottom:0">This is your own listing. You can manage it from <a href="my-listings.html" style="color:var(--accent);font-weight:700">My Listings</a>.</div>`
            : `<button type="submit" class="btn btn-primary btn-block btn-lg" id="request-book-btn" disabled>Request to Book</button>`
          }
        </form>

        ${windowsHtml}
        ${bookedListHtml}
      </aside>
    </div>
  `;

  window.utils.renderIcons();

  // Gallery thumbnail click
  document.querySelectorAll('.gallery-thumb').forEach((thumb) => {
    thumb.addEventListener('click', () => {
      document.querySelectorAll('.gallery-thumb').forEach((t) => t.classList.remove('active'));
      thumb.classList.add('active');
      const mainImg = document.getElementById('main-product-img');
      if (mainImg) mainImg.src = thumb.dataset.img;
    });
  });

  // Contact owner modal
  const contactModal = document.getElementById('contact-modal');
  document.getElementById('contact-owner-btn').addEventListener('click', () => {
    if (!window.auth.isLoggedIn()) {
      window.utils.showToast('Please sign in to view owner contact details', 'error');
      return;
    }
    document.getElementById('contact-modal-body').innerHTML = `
      <div style="display:flex;align-items:center;gap:14px;margin-bottom:16px">
        ${window.utils.renderAvatar(product.owner, 48)}
        <div>
          <strong>${window.utils.escapeHtml(product.owner.fullName)}</strong>
          <div style="font-size:0.85rem;color:var(--text-secondary)">${window.utils.escapeHtml(product.area)}, ${window.utils.escapeHtml(product.city)}</div>
        </div>
      </div>
      <div class="card-muted">
        <div style="margin-bottom:8px"><strong>Mobile Number:</strong> ${window.utils.escapeHtml(product.owner.mobileNumber || 'Shared upon booking')}</div>
        <div style="font-size:0.86rem;color:var(--text-secondary)">Send a booking request using the sticky calendar to confirm dates and arrange a meetup spot.</div>
      </div>
    `;
    contactModal.classList.add('open');
    window.utils.renderIcons();
  });
  document.getElementById('close-contact-modal').addEventListener('click', () => contactModal.classList.remove('open'));
  contactModal.addEventListener('click', (e) => { if (e.target === contactModal) contactModal.classList.remove('open'); });

  // Live availability check via backend
  const startInput = document.getElementById('book-start');
  const endInput = document.getElementById('book-end');
  const statusEl = document.getElementById('availability-status');
  const daysEl = document.getElementById('summary-days');
  const totalEl = document.getElementById('summary-total');
  const bookBtn = document.getElementById('request-book-btn');

  async function verifyDates() {
    const start = startInput.value;
    const end = endInput.value;
    if (!start || !end) {
      statusEl.style.display = 'none';
      if (bookBtn) bookBtn.disabled = true;
      return;
    }
    try {
      const check = await window.api.get(`/products/${productId}/availability/check?startDate=${start}&endDate=${end}`);
      daysEl.textContent = `${check.rentalDays} day${check.rentalDays === 1 ? '' : 's'}`;
      totalEl.textContent = window.utils.formatCurrency(check.totalRent || 0);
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

  if (!isOwner) {
    document.getElementById('booking-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      if (!window.auth.isLoggedIn()) {
        window.utils.showToast('Please sign in to send a booking request', 'error');
        setTimeout(() => { window.location.href = 'login.html'; }, 800);
        return;
      }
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
