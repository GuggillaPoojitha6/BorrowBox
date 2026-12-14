// Shared UI utilities, formatters, toasts, and inline SVG artwork.
window.utils = (function () {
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

  function formatCondition(cond) {
    const map = {
      BRAND_NEW: 'Brand New',
      LIKE_NEW: 'Like New',
      GOOD: 'Good',
      FAIR: 'Fair'
    };
    return map[cond] || cond || '';
  }

  function statusBadge(status) {
    const s = String(status || '').toUpperCase();
    let cls = 'badge-muted';
    if (['ACTIVE', 'ACCEPTED', 'RESOLVED'].includes(s)) cls = 'badge-mint';
    else if (['COMPLETED', 'REJECTED', 'SUSPENDED', 'DISMISSED', 'REMOVED'].includes(s)) cls = 'badge-dark';
    else if (['PENDING', 'OPEN', 'UNDER_REVIEW', 'PAUSED', 'DRAFT'].includes(s)) cls = 'badge-outline';
    return '<span class="badge ' + cls + '">' + escapeHtml(s.replace(/_/g, ' ')) + '</span>';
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

  function renderProductCard(product, options = {}) {
    const imgUrl = product.images && product.images.length
      ? window.api.resolveAssetUrl(product.images[0].imageUrl)
      : '';
    const detailHref = window.auth.pageUrl('product-details.html') + '?id=' + product.productId;
    const favActive = product.favourite ? 'active' : '';
    const showFav = options.showFav !== false;

    return `
      <article class="product-card" data-product-id="${product.productId}">
        <div class="product-card-media">
          <a href="${detailHref}">
            ${imgUrl
              ? `<img src="${escapeHtml(imgUrl)}" alt="${escapeHtml(product.title)}" loading="lazy">`
              : `<div class="product-card-placeholder">
                   <i data-lucide="package" style="width:40px;height:40px"></i>
                   <span style="font-size:0.8rem;font-weight:600">${escapeHtml(product.category ? product.category.categoryName : 'Item')}</span>
                 </div>`
            }
          </a>
          ${showFav ? `
            <button class="fav-btn ${favActive}" type="button" title="Toggle favourite" onclick="window.handleToggleFavourite(${product.productId}, this)">
              <i data-lucide="heart" style="width:17px;height:17px"></i>
            </button>` : ''}
          <span class="condition-chip">${escapeHtml(formatCondition(product.condition))}</span>
        </div>
        <div class="product-card-body">
          <a href="${detailHref}">
            <h3 class="product-card-title">${escapeHtml(product.title)}</h3>
          </a>
          <div class="product-card-loc">
            <i data-lucide="map-pin" style="width:14px;height:14px;color:var(--accent)"></i>
            <span>${escapeHtml(product.area)}, ${escapeHtml(product.city)}</span>
          </div>
          <div class="product-card-footer">
            <div class="price-tag">${formatCurrency(product.dailyRent)} <span>/ day</span></div>
            <a href="${detailHref}" class="btn btn-mint btn-sm">View</a>
          </div>
        </div>
      </article>
    `;
  }

  function getExchangeIllustrationSvg() {
    return `
      <svg viewBox="0 0 460 280" fill="none" xmlns="http://www.w3.org/2000/svg" style="width:100%;height:auto">
        <circle cx="230" cy="145" r="118" fill="#E1F5EF"/>
        <circle cx="92" cy="70" r="24" fill="#E1F5EF"/>
        <circle cx="385" cy="215" r="30" fill="#E1F5EF"/>
        <rect x="60" y="232" width="340" height="8" rx="4" fill="#E5ECE9"/>
        <!-- Left Person (Owner) -->
        <circle cx="145" cy="96" r="24" fill="#172B3A"/>
        <path d="M108 175C108 145 125 128 145 128C165 128 182 145 182 175V232H108V175Z" fill="#159D87"/>
        <path d="M174 152L214 146" stroke="#172B3A" stroke-width="10" stroke-linecap="round"/>
        <!-- Right Person (Borrower) -->
        <circle cx="315" cy="98" r="24" fill="#172B3A"/>
        <path d="M278 175C278 145 295 128 315 128C335 128 352 145 352 175V232H278V175Z" fill="#172B3A"/>
        <path d="M286 152L246 146" stroke="#159D87" stroke-width="10" stroke-linecap="round"/>
        <!-- Shared Rental Box -->
        <rect x="196" y="116" width="68" height="58" rx="10" fill="#FFFFFF" stroke="#159D87" stroke-width="3"/>
        <path d="M196 134H264" stroke="#E5ECE9" stroke-width="2.5"/>
        <path d="M222 116V134H238V116" fill="#E1F5EF" stroke="#159D87" stroke-width="2"/>
        <circle cx="230" cy="153" r="6" fill="#159D87"/>
      </svg>
    `;
  }

  return {
    showToast,
    escapeHtml,
    formatCurrency,
    formatDate,
    formatCondition,
    statusBadge,
    renderIcons,
    getInitials,
    renderAvatar,
    renderProductCard,
    getExchangeIllustrationSvg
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
