// Airbnb-Inspired Two-Row Marketplace Header, Role-Separated Navigation,
// Theme Toggle, Admin Topbar Shell, and Minimal Footer.
window.navbar = (function () {
  function pageUrl(p) {
    return window.auth.pageUrl(p);
  }

  async function render(activeKey = 'home', options = {}) {
    const navMount = document.getElementById('navbar-root');
    const footerMount = document.getElementById('footer-root');
    const user = window.auth.getUser();
    const isLoggedIn = window.auth.isLoggedIn();
    const activeRole = window.auth.getActiveRole();
    const isAdminPage = Boolean(options.adminMode);
    const showCategoryBar = Boolean(options.showCategoryBar) && !(isLoggedIn && activeRole === 'OWNER') && !isAdminPage;

    if (navMount) {
      if (isAdminPage) {
        navMount.innerHTML = buildAdminTopbar(user);
      } else {
        navMount.innerHTML = buildUserNavbar(activeKey, user, isLoggedIn, activeRole, showCategoryBar, options);
      }
      bindEvents(isLoggedIn, isAdminPage, options);
      if (isLoggedIn && !isAdminPage) {
        loadNotificationsPreview();
      }
      if (showCategoryBar) {
        loadNavbarCategories(options.selectedCategoryId || '', options.onCategorySelect);
      }
      window.bbTheme.set(window.bbTheme.get());
      window.utils.renderIcons();
    }

    if (footerMount && !footerMount.innerHTML.trim()) {
      footerMount.innerHTML = buildFooter(isLoggedIn, isAdminPage);
      const helpLink = footerMount.querySelector('#footer-help-btn');
      if (helpLink) helpLink.addEventListener('click', openHelpModal);
      window.utils.renderIcons();
    }
  }

  function buildUserNavbar(activeKey, user, isLoggedIn, activeRole, showCategoryBar) {
    const loc = window.auth.getLocation();
    const locLabel = loc.city ? loc.city : 'Anywhere';
    const isOwner = isLoggedIn && activeRole === 'OWNER';
    const brandTarget = !isLoggedIn ? '../index.html' : (isOwner ? pageUrl('owner-dashboard.html') : pageUrl('home.html'));

    const borrowerLinks = `
      <a href="${pageUrl('home.html')}" class="nav-link ${activeKey === 'home' || activeKey === 'explore' ? 'active' : ''}">
        Explore
      </a>
      ${isLoggedIn ? `
        <a href="${pageUrl('my-bookings.html')}" class="nav-link ${activeKey === 'my-bookings' || activeKey === 'bookings' ? 'active' : ''}">
          My Bookings
        </a>
        <a href="${pageUrl('favourites.html')}" class="nav-link ${activeKey === 'favourites' ? 'active' : ''}">
          Favourites
        </a>
      ` : ''}
    `;

    const ownerLinks = `
      <a href="${pageUrl('owner-dashboard.html')}" class="nav-link ${activeKey === 'dashboard' ? 'active' : ''}">
        Dashboard
      </a>
      <a href="${pageUrl('my-listings.html')}" class="nav-link ${activeKey === 'my-listings' ? 'active' : ''}">
        My Listings
      </a>
      <a href="${pageUrl('list-item.html')}" class="nav-link ${activeKey === 'add-listing' || activeKey === 'list-item' ? 'active' : ''}">
        Add Listing
      </a>
      <a href="${pageUrl('booking-requests.html')}" class="nav-link ${activeKey === 'booking-requests' || activeKey === 'bookings' ? 'active' : ''}">
        Booking Requests
      </a>
      <a href="${pageUrl('booking-requests.html')}?view=rentals" class="nav-link ${activeKey === 'my-rentals' ? 'active' : ''}">
        My Rentals
      </a>
    `;

    return `
      <header class="navbar" id="main-navbar">
        <div class="container">
          <!-- Row 1: Logo | Compact Search (Borrower/Guest) | Role Links + Utilities -->
          <div class="navbar-row-1">
            <a href="${brandTarget}" class="brand">
              <span class="brand-mark"><i data-lucide="package" style="width:20px;height:20px"></i></span>
              <span>BorrowBox</span>
            </a>

            ${!isOwner ? `
              <form class="nav-compact-search" id="nav-compact-search-form" role="search">
                <input type="text" class="nav-compact-loc" id="nav-search-city" value="${window.utils.escapeHtml(loc.city || '')}" placeholder="City" aria-label="Search city">
                <input type="text" class="nav-compact-q" id="nav-search-q" placeholder="Search drills, cameras, speakers..." aria-label="Search gear">
                <button type="submit" class="nav-compact-btn" aria-label="Search">
                  <i data-lucide="search" style="width:15px;height:15px"></i>
                </button>
              </form>
            ` : ''}

            <nav class="nav-links" id="main-nav-links" aria-label="${isOwner ? 'Owner Navigation' : 'Borrower Navigation'}">
              ${isOwner ? ownerLinks : borrowerLinks}
            </nav>

            <div class="nav-actions">
              ${isLoggedIn ? `
                <a href="${pageUrl('messages.html')}" class="icon-btn ${activeKey === 'messages' ? 'active' : ''}" title="Messages" aria-label="Messages">
                  <i data-lucide="message-circle" style="width:17px;height:17px"></i>
                </a>

                <a href="${pageUrl('notifications.html')}" class="icon-btn ${activeKey === 'notifications' ? 'active' : ''}" title="Notifications" aria-label="Notifications">
                  <i data-lucide="bell" style="width:17px;height:17px"></i>
                  <span class="badge-count" id="nav-notif-badge" style="display:none">0</span>
                </a>
              ` : ''}

              <button type="button" class="theme-switch-pill" data-theme-toggle title="Switch Theme" aria-label="Switch Theme">
                <i data-lucide="sun" style="width:16px;height:16px"></i><span class="theme-switch-label">Bright Mode</span>
              </button>

              ${isLoggedIn ? `
                <div class="dropdown-wrap">
                  <button type="button" class="avatar-btn" id="profile-menu-btn" aria-haspopup="true" aria-expanded="false">
                    ${window.utils.renderAvatar(user, 31)}
                    <span class="avatar-btn-label">${window.utils.escapeHtml(user ? user.fullName.split(' ')[0] : 'Profile')}</span>
                    <i data-lucide="chevron-down" style="width:14px;height:14px;color:var(--text-secondary)"></i>
                  </button>
                  <div class="popover-menu" id="profile-popover">
                    <div class="popover-header">
                      <strong>${window.utils.escapeHtml(user ? user.fullName : 'Member')}</strong>
                      <span>${isOwner ? 'Owner Mode' : 'Borrower Mode'} &bull; ${window.utils.escapeHtml(locLabel)}</span>
                    </div>
                    <a href="${pageUrl('profile.html')}" class="popover-item">
                      <i data-lucide="user" style="width:16px;height:16px"></i> My Profile
                    </a>
                    <a href="${pageUrl('location.html')}" class="popover-item">
                      <i data-lucide="map-pin" style="width:16px;height:16px"></i> Change City (${window.utils.escapeHtml(locLabel)})
                    </a>
                    <button type="button" class="popover-item accent" id="popover-switch-role">
                      <i data-lucide="repeat" style="width:16px;height:16px"></i>
                      ${isOwner ? 'Switch to Borrower' : 'Switch to Owner'}
                    </button>
                    ${!isOwner ? `
                      <a href="${pageUrl('booking-history.html')}" class="popover-item">
                        <i data-lucide="history" style="width:16px;height:16px"></i> Booking History
                      </a>
                    ` : ''}
                    <a href="${pageUrl('reviews.html')}" class="popover-item">
                      <i data-lucide="star" style="width:16px;height:16px"></i> Reviews
                    </a>
                    <button type="button" class="popover-item" id="popover-help-btn">
                      <i data-lucide="life-buoy" style="width:16px;height:16px"></i> Help &amp; Support
                    </button>
                    <div class="popover-divider"></div>
                    <button type="button" class="popover-item danger" id="logout-btn">
                      <i data-lucide="log-out" style="width:16px;height:16px"></i> Logout
                    </button>
                  </div>
                </div>
              ` : `
                <a href="${pageUrl('login.html')}" class="btn btn-outline btn-sm btn-pill">Sign In</a>
                <a href="${pageUrl('register.html')}" class="btn btn-primary btn-sm btn-pill">Sign Up</a>
              `}

              <button type="button" class="icon-btn mobile-menu-toggle" id="mobile-menu-btn" aria-label="Toggle Menu">
                <i data-lucide="menu" style="width:18px;height:18px"></i>
              </button>
            </div>
          </div>
        </div>

        ${showCategoryBar ? `
          <!-- Row 2: Cohesive Horizontal Category Thumbnails -->
          <div class="navbar-row-2">
            <div class="container">
              <div class="nav-category-strip" id="nav-category-strip" aria-label="Product categories"></div>
            </div>
          </div>
        ` : ''}
      </header>
    `;
  }

  function buildAdminTopbar(user) {
    return `
      <header class="admin-topbar">
        <div style="display:flex;align-items:center;gap:12px">
          <button type="button" class="icon-btn" id="admin-sidebar-toggle" aria-label="Toggle sidebar">
            <i data-lucide="panel-left" style="width:18px;height:18px"></i>
          </button>
          <div>
            <div style="font-size:0.72rem;font-weight:700;color:var(--accent-dark);text-transform:uppercase;letter-spacing:0.05em">Admin Console</div>
            <div style="font-size:1.04rem;font-weight:800;color:var(--text-navy)" id="admin-topbar-title">Dashboard</div>
          </div>
        </div>

        <div class="admin-topbar-search">
          <i data-lucide="search" style="width:15px;height:15px;color:var(--text-secondary);flex-shrink:0"></i>
          <input type="text" id="admin-topbar-search-input" placeholder="Search users, listings, bookings...">
        </div>

        <div style="display:flex;align-items:center;gap:10px">
          <button type="button" class="theme-switch-pill" data-theme-toggle title="Switch Theme" aria-label="Switch Theme">
            <i data-lucide="sun" style="width:16px;height:16px"></i><span class="theme-switch-label">Bright Mode</span>
          </button>

          <div class="dropdown-wrap">
            <button type="button" class="avatar-btn" id="profile-menu-btn" aria-haspopup="true" aria-expanded="false">
              ${window.utils.renderAvatar(user, 31)}
              <span class="avatar-btn-label">${window.utils.escapeHtml(user ? user.fullName : 'Admin')}</span>
              <i data-lucide="chevron-down" style="width:14px;height:14px;color:var(--text-secondary)"></i>
            </button>
            <div class="popover-menu" id="profile-popover">
              <div class="popover-header">
                <strong>${window.utils.escapeHtml(user ? user.fullName : 'Administrator')}</strong>
                <span>${window.utils.escapeHtml(user ? user.email : '')}</span>
              </div>
              <button type="button" class="popover-item" id="admin-top-settings-btn">
                <i data-lucide="settings" style="width:16px;height:16px"></i> Settings &amp; Audit
              </button>
              <div class="popover-divider"></div>
              <button type="button" class="popover-item danger" id="admin-top-logout-btn">
                <i data-lucide="log-out" style="width:16px;height:16px"></i> Logout
              </button>
            </div>
          </div>
        </div>
      </header>
    `;
  }

  function buildFooter(isLoggedIn, isAdminPage) {
    if (isAdminPage) {
      return `
        <footer class="footer" style="padding:18px 28px">
          <div class="footer-inner">
            <div><strong style="color:var(--text-navy)">BorrowBox Admin</strong> &mdash; Platform Oversight</div>
            <div>Manual Peer-to-Peer Ledger</div>
          </div>
        </footer>
      `;
    }
    return `
      <footer class="footer">
        <div class="container footer-inner">
          <div style="display:flex;align-items:center;gap:8px">
            <span class="brand-mark" style="width:26px;height:26px;border-radius:7px"><i data-lucide="package" style="width:14px;height:14px"></i></span>
            <strong style="color:var(--text-navy)">BorrowBox</strong>
            <span>&mdash; Share. Rent. Save.</span>
          </div>
          <div class="footer-links">
            <a href="${pageUrl('location.html')}">Select City</a>
            ${isLoggedIn ? `<a href="${pageUrl('disputes.html')}">Resolution Center</a>` : `<a href="${pageUrl('login.html')}">Sign In</a>`}
            <button type="button" id="footer-help-btn" style="border:none;background:transparent;color:inherit;font:inherit;cursor:pointer;padding:0">Help &amp; Support</button>
          </div>
          <div style="font-size:0.8rem">Direct peer-to-peer meetups &bull; Manual exchange only</div>
        </div>
      </footer>
    `;
  }

  function openHelpModal() {
    let modal = document.getElementById('bb-help-modal');
    if (!modal) {
      modal = document.createElement('div');
      modal.id = 'bb-help-modal';
      modal.className = 'modal-backdrop';
      modal.innerHTML = `
        <div class="modal-card">
          <div class="modal-header">
            <h3>BorrowBox Help &amp; Support</h3>
            <button type="button" class="icon-btn" id="bb-help-close" aria-label="Close"><i data-lucide="x" style="width:18px;height:18px"></i></button>
          </div>
          <div class="alert alert-mint" style="margin-bottom:16px">
            <strong>Manual Exchange Only:</strong> BorrowBox never uses online payment gateways. After booking approval, both parties settle in person and confirm the manual exchange before pickup.
          </div>
          <div style="display:flex;flex-direction:column;gap:10px;font-size:0.9rem">
            <div class="card-muted" style="padding:14px">
              <strong>Verified Handover &amp; Pickup Code</strong>
              <p style="margin:4px 0 0;color:var(--text-secondary)">Pickup unlocks only after both borrower and owner confirm the manual exchange in BorrowBox.</p>
            </div>
            <div class="card-muted" style="padding:14px">
              <strong>Dispute Resolution</strong>
              <p style="margin:4px 0 0;color:var(--text-secondary)">Report condition mismatches or meetup issues with photo evidence from your booking or Resolution Center.</p>
            </div>
          </div>
          <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:18px">
            ${window.auth.isLoggedIn() ? `<a href="${pageUrl('disputes.html')}" class="btn btn-primary btn-sm">Resolution Center</a>` : ''}
            <button type="button" class="btn btn-outline btn-sm" id="bb-help-done">Close</button>
          </div>
        </div>
      `;
      document.body.appendChild(modal);
      modal.querySelector('#bb-help-close').addEventListener('click', () => modal.classList.remove('open'));
      modal.querySelector('#bb-help-done').addEventListener('click', () => modal.classList.remove('open'));
      modal.addEventListener('click', (e) => {
        if (e.target === modal) modal.classList.remove('open');
      });
    }
    modal.classList.add('open');
    window.utils.renderIcons();
  }

  async function loadNavbarCategories(selectedCategoryId, onSelectCallback) {
    const strip = document.getElementById('nav-category-strip');
    if (!strip) return;
    try {
      const raw = await window.api.get('/categories');
      const categories = window.utils.sortCategoriesByPriority(raw || []);
      const allImg = window.utils.getCategoryImage(null);
      const allBtn = `
        <button type="button" class="category-thumb-pill ${!selectedCategoryId ? 'active' : ''}" data-cat="">
          <img src="${window.utils.escapeHtml(allImg)}" alt="All Items">
          <span>All Items</span>
        </button>
      `;
      const catBtns = categories.map((c) => `
        <button type="button" class="category-thumb-pill ${String(selectedCategoryId) === String(c.categoryId) ? 'active' : ''}" data-cat="${c.categoryId}">
          <img src="${window.utils.escapeHtml(window.utils.getCategoryImage(c))}" alt="${window.utils.escapeHtml(c.categoryName)}">
          <span>${window.utils.escapeHtml(c.categoryName)}</span>
        </button>
      `).join('');
      strip.innerHTML = allBtn + catBtns;

      strip.querySelectorAll('.category-thumb-pill').forEach((btn) => {
        btn.addEventListener('click', () => {
          strip.querySelectorAll('.category-thumb-pill').forEach((b) => b.classList.remove('active'));
          btn.classList.add('active');
          if (typeof onSelectCallback === 'function') {
            onSelectCallback(btn.dataset.cat);
          } else {
            const target = pageUrl('home.html') + (btn.dataset.cat ? '?categoryId=' + encodeURIComponent(btn.dataset.cat) : '');
            window.location.href = target;
          }
        });
      });
    } catch {
      strip.innerHTML = '';
    }
  }

  function bindEvents(isLoggedIn, isAdminPage, options) {
    document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        window.bbTheme.toggle();
      });
    });

    const closeAllPopovers = () => {
      document.querySelectorAll('.popover-menu.open').forEach((el) => el.classList.remove('open'));
      const profBtn = document.getElementById('profile-menu-btn');
      if (profBtn) profBtn.setAttribute('aria-expanded', 'false');
    };

    const profBtn = document.getElementById('profile-menu-btn');
    const profPop = document.getElementById('profile-popover');
    if (profBtn && profPop) {
      profBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        const isOpen = profPop.classList.contains('open');
        closeAllPopovers();
        if (!isOpen) {
          profPop.classList.add('open');
          profBtn.setAttribute('aria-expanded', 'true');
        }
      });
    }

    document.addEventListener('click', closeAllPopovers);

    const mobileBtn = document.getElementById('mobile-menu-btn');
    const navLinks = document.getElementById('main-nav-links');
    if (mobileBtn && navLinks) {
      mobileBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        navLinks.classList.toggle('mobile-open');
      });
    }

    const compactForm = document.getElementById('nav-compact-search-form');
    if (compactForm) {
      compactForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const city = document.getElementById('nav-search-city').value.trim();
        const q = document.getElementById('nav-search-q').value.trim();
        if (typeof options.onCompactSearch === 'function') {
          options.onCompactSearch({ city, q });
          return;
        }
        const qs = new URLSearchParams();
        if (city) qs.set('city', city);
        if (q) qs.set('q', q);
        window.location.href = pageUrl('home.html') + (qs.toString() ? '?' + qs.toString() : '') + '#explore';
      });
    }

    const popRoleBtn = document.getElementById('popover-switch-role');
    if (popRoleBtn) {
      popRoleBtn.addEventListener('click', () => {
        const next = window.auth.getActiveRole() === 'OWNER' ? 'BORROWER' : 'OWNER';
        window.auth.setActiveRole(next, true);
      });
    }

    const helpBtn = document.getElementById('popover-help-btn');
    if (helpBtn) {
      helpBtn.addEventListener('click', () => {
        closeAllPopovers();
        openHelpModal();
      });
    }

    const logoutBtn = document.getElementById('logout-btn');
    if (logoutBtn) logoutBtn.addEventListener('click', () => window.auth.logout(false));

    const adminTopSettings = document.getElementById('admin-top-settings-btn');
    if (adminTopSettings) {
      adminTopSettings.addEventListener('click', () => {
        closeAllPopovers();
        if (typeof window.switchAdminTab === 'function') window.switchAdminTab('settings');
      });
    }
    const adminTopLogout = document.getElementById('admin-top-logout-btn');
    if (adminTopLogout) adminTopLogout.addEventListener('click', () => window.auth.logout(true));

    if (!isAdminPage) {
      const navbarEl = document.getElementById('main-navbar');
      if (navbarEl) {
        window.addEventListener('scroll', () => {
          navbarEl.classList.toggle('scrolled', window.scrollY > 10);
        }, { passive: true });
      }
    }
  }

  async function loadNotificationsPreview() {
    const badge = document.getElementById('nav-notif-badge');
    try {
      const countRes = await window.api.get('/notifications/unread-count');
      const count = countRes ? Number(countRes.unreadCount || 0) : 0;
      if (badge) {
        badge.textContent = count > 99 ? '99+' : String(count);
        badge.style.display = count > 0 ? 'inline-flex' : 'none';
      }
    } catch {
      // Non-blocking
    }
  }

  return { render, loadNotificationsPreview, openHelpModal };
})();
