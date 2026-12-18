// Shared UI utilities, formatters, toasts, skeletons, category priority & local image helpers.
window.utils = (function () {
  (function ensureFonts() {
    if (!document.querySelector('link[data-bb-fonts]')) {
      const link = document.createElement('link');
      link.rel = 'stylesheet';
      link.setAttribute('data-bb-fonts', '1');
      link.href = 'https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap';
      document.head.appendChild(link);
    }
  })();

  function assetPrefix() {
    return window.location.pathname.includes('/pages/') ? '../assets/' : 'assets/';
  }

  function ensureToastContainer() {
    let el = document.getElementById('toast-container');
    if (!el) {
      el = document.createElement('div');
      el.id = 'toast-container';
      el.className = 'toast-container';
      document.body.appendChild(el);
    }
    return el;
  }

  function showToast(message, type = 'success') {
    const container = ensureToastContainer();
    const toast = document.createElement('div');
    toast.className = 'toast ' + type;
    toast.innerHTML = '<span>' + escapeHtml(message) + '</span>';
    container.appendChild(toast);
    setTimeout(() => {
      toast.style.opacity = '0';
      toast.style.transition = 'opacity 0.2s ease';
      setTimeout(() => toast.remove(), 220);
    }, 3600);
  }

  function escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function formatCurrency(val) {
    const num = Number(val || 0);
    return '₹' + num.toLocaleString('en-IN', { minimumFractionDigits: 0, maximumFractionDigits: 2 });
  }

  function formatDate(isoOrDate) {
    if (!isoOrDate) return '—';
    const d = new Date(isoOrDate);
    if (isNaN(d.getTime())) return isoOrDate;
    return d.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
  }

  function formatDateTime(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    if (isNaN(d.getTime())) return iso;
    return d.toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });
  }

  function formatCondition(cond) {
    const map = { BRAND_NEW: 'Brand New', LIKE_NEW: 'Like New', GOOD: 'Good', FAIR: 'Fair' };
    return map[cond] || cond || '';
  }

  function statusBadge(status) {
    const s = String(status || '').toUpperCase();
    let cls = 'badge-muted';
    if (['ACTIVE', 'APPROVED', 'CONFIRMED', 'RESOLVED', 'REFUNDED'].includes(s)) cls = 'badge-mint';
    else if (['PENDING', 'BORROWER_REPORTED', 'RETURN_REQUESTED', 'REFUND_PENDING', 'UNDER_REVIEW', 'OPEN', 'HELD'].includes(s)) cls = 'badge-warn';
    else if (['RETURNED', 'PARTIALLY_REFUNDED', 'PARTIAL_DEDUCTED'].includes(s)) cls = 'badge-info';
    else if (['REJECTED', 'SUSPENDED', 'DISPUTED', 'FORFEITED', 'REMOVED'].includes(s)) cls = 'badge-danger';
    else if (['COMPLETED', 'CANCELLED', 'DISMISSED', 'PAUSED', 'DRAFT'].includes(s)) cls = 'badge-dark';
    return '<span class="badge ' + cls + '">' + escapeHtml(s.replace(/_/g, ' ')) + '</span>';
  }

  function formatPaymentStatusLabel(status) {
    const map = {
      PENDING: 'Pending Manual Exchange',
      BORROWER_REPORTED: 'Reported by Borrower (Awaiting Owner Acknowledgement)',
      CONFIRMED: 'Acknowledged by Both Parties (Manual Ledger)',
      PARTIALLY_REFUNDED: 'Partially Settled',
      REFUNDED: 'Settled / Returned',
      DISPUTED: 'Under Dispute',
      CANCELLED: 'Cancelled'
    };
    return map[status] || (status ? String(status).replace(/_/g, ' ') : 'Not initiated');
  }

  function formatDepositStatusLabel(status) {
    const map = {
      HELD: 'Recorded as Held by Owner (Manual Ledger)',
      REFUND_PENDING: 'Return Inspected — Manual Settlement Pending',
      REFUNDED: 'Manual Deposit Settlement Recorded',
      PARTIAL_DEDUCTED: 'Partial Deduction Recorded',
      FORFEITED: 'Forfeited'
    };
    return map[status] || (status ? String(status).replace(/_/g, ' ') : 'No deposit record');
  }

  function renderBookingStepper(bookingStatus) {
    const s = String(bookingStatus || '').toUpperCase();
    if (['REJECTED', 'CANCELLED', 'DISPUTED'].includes(s)) {
      return `<div class="workflow-steps"><span class="workflow-step current">${escapeHtml(s)}</span></div>`;
    }
    const steps = [
      { key: 'PENDING', label: 'Requested' },
      { key: 'APPROVED', label: 'Approved' },
      { key: 'CONFIRMED', label: 'Confirmed' },
      { key: 'ACTIVE', label: 'Active' },
      { key: 'RETURN_REQUESTED', label: 'Return Req.' },
      { key: 'RETURNED', label: 'Inspected' },
      { key: 'COMPLETED', label: 'Completed' }
    ];
    const idx = steps.findIndex((st) => st.key === s);
    return `
      <div class="workflow-steps" aria-label="Booking progress">
        ${steps.map((st, i) => {
          const cls = i < idx ? 'done' : (i === idx ? 'current' : '');
          return `<span class="workflow-step ${cls}">${st.label}</span>`;
        }).join('')}
      </div>
    `;
  }

  function renderIcons() {
    if (window.lucide && typeof window.lucide.createIcons === 'function') {
      window.lucide.createIcons();
    }
  }

  function getInitials(name) {
    if (!name) return 'BB';
    const parts = name.trim().split(/\s+/);
    return (parts[0][0] + (parts[1] ? parts[1][0] : '')).toUpperCase();
  }

  function renderAvatar(user, sizePx = 32) {
    if (user && user.profileImage) {
      const url = window.api.resolveAssetUrl(user.profileImage);
      return '<div class="avatar-circle" style="width:' + sizePx + 'px;height:' + sizePx + 'px"><img src="' + escapeHtml(url) + '" alt="Avatar"></div>';
    }
    return '<div class="avatar-circle" style="width:' + sizePx + 'px;height:' + sizePx + 'px">' + escapeHtml(getInitials(user && user.fullName)) + '</div>';
  }

  // Dynamic category priority (no hardcoded category IDs; Furniture is lowest priority)
  function getCategoryPriority(categoryName) {
    const n = String(categoryName || '').toLowerCase();
    if (n.includes('tool') || n.includes('equipment')) return 1;
    if (n.includes('electronic') || n.includes('gadget') || n.includes('appliance')) return 2;
    if (n.includes('camera') || n.includes('photo')) return 3;
    if (n.includes('audio') || n.includes('music')) return 4;
    if (n.includes('sport') || n.includes('fitness')) return 5;
    if (n.includes('outdoor') || n.includes('travel')) return 6;
    if (n.includes('party') || n.includes('event')) return 7;
    if (n.includes('study') || n.includes('office')) return 8;
    if (n.includes('kitchen')) return 9;
    if (n.includes('baby') || n.includes('kid')) return 10;
    if (n.includes('other')) return 11;
    if (n.includes('furniture') || n.includes('home')) return 99;
    return 50;
  }

  function sortCategoriesByPriority(categories) {
    if (!Array.isArray(categories)) return [];
    return [...categories].sort((a, b) => {
      const pa = getCategoryPriority(a.categoryName);
      const pb = getCategoryPriority(b.categoryName);
      if (pa !== pb) return pa - pb;
      return String(a.categoryName || '').localeCompare(String(b.categoryName || ''));
    });
  }

  function getCategoryImage(category) {
    const base = assetPrefix() + 'images/categories/';
    if (!category) return base + 'all.svg';
    const n = String(category.categoryName || '').toLowerCase();
    if (n.includes('tool')) return base + 'tools.svg';
    if (n.includes('electronic') || n.includes('gadget') || n.includes('appliance')) return base + 'electronics.svg';
    if (n.includes('camera') || n.includes('photo')) return base + 'cameras.svg';
    if (n.includes('audio') || n.includes('music')) return base + 'audio.svg';
    if (n.includes('sport') || n.includes('fitness')) return base + 'fitness.svg';
    if (n.includes('outdoor') || n.includes('travel')) return base + 'outdoor.svg';
    if (n.includes('party') || n.includes('event')) return base + 'party.svg';
    if (n.includes('study') || n.includes('office') || n.includes('kitchen')) return base + 'study.svg';
    if (n.includes('baby') || n.includes('kid')) return base + 'kids.svg';
    if (n.includes('furniture') || n.includes('home')) return base + 'furniture.svg';
    return base + 'all.svg';
  }

  function getProductFallbackImage(product) {
    const base = assetPrefix() + 'images/items/';
    const cat = String((product && product.category && product.category.categoryName) || '').toLowerCase();
    const title = String((product && product.title) || '').toLowerCase();
    if (title.includes('drill') || cat.includes('tool')) return base + 'power-drill.svg';
    if (title.includes('camera') || cat.includes('camera')) return base + 'dslr-camera.svg';
    if (title.includes('projector')) return base + 'home-projector.svg';
    if (title.includes('laptop') || cat.includes('electronic')) return base + 'laptop-workstation.svg';
    if (title.includes('speaker') || title.includes('mic') || cat.includes('audio')) return base + 'bluetooth-speaker.svg';
    if (cat.includes('sport') || cat.includes('fitness')) return base + 'fitness-dumbbells.svg';
    if (cat.includes('outdoor')) return base + 'camping-tent.svg';
    if (cat.includes('party')) return base + 'party-lights.svg';
    if (cat.includes('study') || cat.includes('office')) return base + 'laser-printer.svg';
    if (cat.includes('kid') || cat.includes('baby')) return base + 'kids-stroller.svg';
    return base + 'power-tool-kit.svg';
  }

  function getCategoryIcon(category) {
    const n = String((category && category.categoryName) || '').toLowerCase();
    if (n.includes('tool')) return 'wrench';
    if (n.includes('electronic') || n.includes('gadget')) return 'laptop';
    if (n.includes('camera') || n.includes('photo')) return 'camera';
    if (n.includes('audio') || n.includes('music')) return 'music';
    if (n.includes('sport') || n.includes('fitness')) return 'dumbbell';
    if (n.includes('outdoor') || n.includes('travel')) return 'tent';
    if (n.includes('party') || n.includes('event')) return 'party-popper';
    if (n.includes('study') || n.includes('office')) return 'book-open';
    if (n.includes('baby') || n.includes('kid')) return 'baby';
    if (n.includes('furniture')) return 'armchair';
    return (category && category.icon) || 'package';
  }

  function renderProductSkeletons(count = 8) {
    return Array.from({ length: count }).map(() => `
      <div class="skeleton-card" aria-hidden="true">
        <div class="skeleton skeleton-media"></div>
        <div class="skeleton-body">
          <div class="skeleton skeleton-line mid"></div>
          <div class="skeleton skeleton-line short"></div>
          <div class="skeleton skeleton-line" style="height:20px;margin-top:6px"></div>
        </div>
      </div>
    `).join('');
  }

  function renderStatSkeletons(count = 4) {
    return Array.from({ length: count }).map(() => `
      <div class="stat-card" aria-hidden="true">
        <div style="flex:1">
          <div class="skeleton skeleton-line short" style="height:24px;margin-bottom:8px"></div>
          <div class="skeleton skeleton-line mid" style="height:12px"></div>
        </div>
        <div class="skeleton" style="width:48px;height:48px;border-radius:14px"></div>
      </div>
    `).join('');
  }

  function initScrollReveal() {
    const els = document.querySelectorAll('.reveal');
    if (!els.length) return;
    if (!('IntersectionObserver' in window) || window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      els.forEach((el) => el.classList.add('is-visible'));
      return;
    }
    const obs = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          obs.unobserve(entry.target);
        }
      });
    }, { threshold: 0.08, rootMargin: '0px 0px -24px 0px' });
    els.forEach((el) => obs.observe(el));
  }

  function renderProductCard(product, options = {}) {
    const imgUrl = product.images && product.images.length
      ? window.api.resolveAssetUrl(product.images[0].imageUrl)
      : getProductFallbackImage(product);
    const detailHref = window.auth.pageUrl('product-details.html') + '?id=' + product.productId;
    const favActive = product.favourite ? 'active' : '';
    const showFav = options.showFav !== false;
    const isWeekly = product.pricingPeriod === 'WEEK' && product.weeklyRent;
    const priceVal = isWeekly ? product.weeklyRent : product.dailyRent;
    const priceUnit = isWeekly ? '/ week' : '/ day';
    const ratingVal = Number(product.averageRating || 0);
    const reviewCount = Number(product.reviewCount || 0);
    const catName = product.category ? product.category.categoryName : '';

    return `
      <article class="product-card" data-product-id="${product.productId}">
        <div class="product-card-media">
          <a href="${detailHref}">
            <img src="${escapeHtml(imgUrl)}" alt="${escapeHtml(product.title)}" loading="lazy">
          </a>
          ${catName ? `<span class="category-chip-top">${escapeHtml(catName)}</span>` : ''}
          ${showFav ? `
            <button class="fav-btn ${favActive}" type="button" title="Toggle favourite" aria-label="Toggle favourite" onclick="window.handleToggleFavourite(${product.productId}, this)">
              <i data-lucide="heart" style="width:17px;height:17px"></i>
            </button>` : ''}
          <span class="condition-chip">${escapeHtml(formatCondition(product.condition))}</span>
        </div>
        <div class="product-card-body">
          <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px">
            <a href="${detailHref}" style="flex:1;min-width:0">
              <h3 class="product-card-title">${escapeHtml(product.title)}</h3>
            </a>
            ${reviewCount > 0 ? `<span style="font-size:0.8rem;font-weight:700;color:var(--text-navy);white-space:nowrap"><i data-lucide="star" style="width:13px;height:13px;color:var(--accent);vertical-align:-2px"></i> ${ratingVal.toFixed(1)}</span>` : ''}
          </div>
          <div class="product-card-loc">
            <i data-lucide="map-pin" style="width:14px;height:14px;color:var(--accent);flex-shrink:0"></i>
            <span>${escapeHtml(product.area)}, ${escapeHtml(product.city)}</span>
          </div>
          ${Number(product.securityDeposit) > 0
            ? `<div style="font-size:0.78rem;color:var(--text-secondary)">Deposit: ${formatCurrency(product.securityDeposit)}</div>`
            : `<div style="font-size:0.78rem;color:var(--accent-dark);font-weight:600">No security deposit</div>`
          }
          <div class="product-card-footer">
            <div class="price-tag">${formatCurrency(priceVal)} <span>${priceUnit}</span></div>
            <a href="${detailHref}" class="btn btn-mint btn-sm">View</a>
          </div>
        </div>
      </article>
    `;
  }

  function initBackgroundParallax() {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    const layers = document.querySelectorAll('[data-parallax]');
    if (!layers.length) return;
    let rafId = null;
    window.addEventListener('pointermove', (e) => {
      if (rafId) return;
      rafId = requestAnimationFrame(() => {
        const cx = (e.clientX / window.innerWidth) - 0.5;
        const cy = (e.clientY / window.innerHeight) - 0.5;
        layers.forEach((el) => {
          const depth = Number(el.dataset.parallax || 14);
          el.style.transform = `translate3d(${(cx * depth).toFixed(1)}px, ${(cy * depth).toFixed(1)}px, 0)`;
        });
        rafId = null;
      });
    }, { passive: true });
  }

  return {
    assetPrefix,
    showToast,
    escapeHtml,
    formatCurrency,
    formatDate,
    formatDateTime,
    formatCondition,
    statusBadge,
    formatPaymentStatusLabel,
    formatDepositStatusLabel,
    renderBookingStepper,
    renderIcons,
    getInitials,
    renderAvatar,
    getCategoryPriority,
    sortCategoriesByPriority,
    getCategoryImage,
    getProductFallbackImage,
    getCategoryIcon,
    renderProductSkeletons,
    renderStatSkeletons,
    initScrollReveal,
    initBackgroundParallax,
    renderProductCard
  };
})();

window.handleToggleFavourite = async function (productId, btnEl) {
  if (!window.auth.isLoggedIn()) {
    window.utils.showToast('Please sign in to save items to your favourites', 'error');
    setTimeout(() => {
      window.location.href = window.auth.pageUrl('login.html');
    }, 900);
    return;
  }
  const isActive = btnEl.classList.contains('active');
  try {
    if (isActive) {
      await window.api.delete('/favourites/' + productId);
      btnEl.classList.remove('active');
      window.utils.showToast('Removed from favourites');
    } else {
      await window.api.post('/favourites/' + productId);
      btnEl.classList.add('active');
      window.utils.showToast('Saved to favourites');
    }
  } catch (err) {
    window.utils.showToast(err.message, 'error');
  }
};
