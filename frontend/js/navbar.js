// Shared Horizontal Top Navigation Bar (Airbnb-inspired, strictly no sidebar) & Footer.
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

    if (navMount) {
      if (isAdminPage) {
        navMount.innerHTML = buildAdminNavbar(activeKey, user);
      } else {
        navMount.innerHTML = buildUserNavbar(activeKey, user, isLoggedIn, activeRole);
      }
      bindEvents(isLoggedIn, isAdminPage);
      if (!isAdminPage) {
        loadCategoriesPopover();
      }
      if (isLoggedIn && !isAdminPage) {
        loadNotificationsPreview();
      }
      window.utils.renderIcons();
    }

    if (footerMount && !footerMount.innerHTML.trim()) {
      footerMount.innerHTML = `
        <footer class="footer">
          <div class="container footer-inner">
            <div style="display:flex;align-items:center;gap:10px">
              <span class="brand-mark" style="width:28px;height:28px;border-radius:8px"><i data-lucide="package" style="width:16px;height:16px"></i></span>
              <strong style="color:var(--text-dark)">BorrowBox</strong>
              <span>— Share • Rent • Earn in your city</span>
            </div>
            <div>Direct peer-to-peer meetups • Rental terms agreed & settled directly between members</div>
          </div>
        </footer>
      `;
      window.utils.renderIcons();
    }
  }

  function buildUserNavbar(activeKey, user, isLoggedIn, activeRole) {
    const loc = window.auth.getLocation();
    const locLabel = loc.city ? loc.city : 'Select City';

    return `
      <header class="navbar">
        <div class="container navbar-inner">
          <a href="${pageUrl('home.html')}" class="brand">
            <span class="brand-mark"><i data-lucide="package" style="width:20px;height:20px"></i></span>
            <span>BorrowBox</span>
          </a>

          <nav class="nav-links" id="main-nav-links">
            <a href="${pageUrl('home.html')}" class="nav-link ${activeKey === 'home' ? 'active' : ''}">
              <i data-lucide="home" style="width:16px;height:16px"></i> Home
            </a>

            <div class="dropdown-wrap">
              <button type="button" class="nav-link ${activeKey === 'categories' ? 'active' : ''}" id="categories-dropdown-btn">
                <i data-lucide="layout-grid" style="width:16px;height:16px"></i> Categories
                <i data-lucide="chevron-down" style="width:14px;height:14px"></i>
              </button>
              <div class="popover-menu left" id="categories-popover" style="min-width:230px">
                <div class="popover-header"><strong>Browse Categories</strong><span>Find items near ${window.utils.escapeHtml(locLabel)}</span></div>
                <div id="categories-popover-list"><div style="padding:10px;color:var(--text-secondary);font-size:0.85rem">Loading...</div></div>
              </div>
            </div>

            <a href="${pageUrl('list-item.html')}" class="nav-link ${activeKey === 'list-item' ? 'active' : ''}">
              <i data-lucide="plus-circle" style="width:16px;height:16px"></i> List an Item
            </a>

            <a href="${pageUrl(activeRole === 'OWNER' ? 'booking-requests.html' : 'my-bookings.html')}" class="nav-link ${activeKey === 'bookings' ? 'active' : ''}">
              <i data-lucide="calendar-check" style="width:16px;height:16px"></i> ${activeRole === 'OWNER' ? 'Booking Requests' : 'My Bookings'}
            </a>
          </nav>

          <div class="nav-actions">
            <a href="${pageUrl('location.html')}" class="btn btn-outline btn-sm" title="Change city">
              <i data-lucide="map-pin" style="width:14px;height:14px;color:var(--accent)"></i>
              <span class="role-pill-label">${window.utils.escapeHtml(locLabel)}</span>
            </a>

            ${isLoggedIn ? `
              <button type="button" class="role-pill" id="switch-role-btn" title="Switch between Borrower and Owner mode">
                <i data-lucide="repeat" style="width:14px;height:14px"></i>
                <span class="role-pill-label">${activeRole === 'OWNER' ? 'Owner Mode' : 'Borrower Mode'}</span>
              </button>

              <div class="dropdown-wrap">
                <button type="button" class="icon-btn" id="notif-bell-btn" title="Notifications">
                  <i data-lucide="bell" style="width:18px;height:18px"></i>
                  <span class="badge-count" id="notif-unread-badge" style="display:none">0</span>
                </button>
                <div class="popover-menu" id="notif-popover" style="width:320px">
                  <div class="popover-header" style="display:flex;justify-content:space-between;align-items:center">
                    <strong>Notifications</strong>
                    <a href="${pageUrl('notifications.html')}" style="font-size:0.8rem;color:var(--accent);font-weight:600">View all</a>
                  </div>
                  <div id="notif-popover-list" style="max-height:280px;overflow-y:auto"></div>
                </div>
              </div>

              <div class="dropdown-wrap">
                <button type="button" class="avatar-btn" id="profile-menu-btn">
                  ${window.utils.renderAvatar(user, 32)}
                  <i data-lucide="chevron-down" style="width:15px;height:15px;color:var(--text-secondary)"></i>
                </button>
                <div class="popover-menu" id="profile-popover" style="width:260px">
                  <div class="popover-header">
                    <strong>${window.utils.escapeHtml(user ? user.fullName : 'Member')}</strong>
                    <span>${window.utils.escapeHtml(user ? user.email : '')}</span>
                  </div>
                  <button type="button" class="popover-item accent" id="popover-switch-role">
                    <i data-lucide="repeat" style="width:16px;height:16px"></i>
                    Switch to ${activeRole === 'OWNER' ? 'Borrower' : 'Owner'} Mode
                  </button>
                  <a href="${pageUrl('role-select.html')}" class="popover-item"><i data-lucide="compass" style="width:16px;height:16px"></i> Role Selection</a>
                  <div class="popover-divider"></div>
                  <a href="${pageUrl('owner-dashboard.html')}" class="popover-item"><i data-lucide="layout-dashboard" style="width:16px;height:16px"></i> Owner Dashboard</a>
                  <a href="${pageUrl('my-listings.html')}" class="popover-item"><i data-lucide="boxes" style="width:16px;height:16px"></i> My Listings</a>
                  <a href="${pageUrl('booking-requests.html')}" class="popover-item"><i data-lucide="inbox" style="width:16px;height:16px"></i> Booking Requests</a>
                  <div class="popover-divider"></div>
                  <a href="${pageUrl('my-bookings.html')}" class="popover-item"><i data-lucide="calendar" style="width:16px;height:16px"></i> My Bookings</a>
                  <a href="${pageUrl('booking-history.html')}" class="popover-item"><i data-lucide="history" style="width:16px;height:16px"></i> Booking History</a>
                  <a href="${pageUrl('favourites.html')}" class="popover-item"><i data-lucide="heart" style="width:16px;height:16px"></i> Favourites</a>
                  <a href="${pageUrl('notifications.html')}" class="popover-item"><i data-lucide="bell" style="width:16px;height:16px"></i> Notifications</a>
                  <a href="${pageUrl('disputes.html')}" class="popover-item"><i data-lucide="shield-alert" style="width:16px;height:16px"></i> Disputes</a>
                  <a href="${pageUrl('profile.html')}" class="popover-item"><i data-lucide="user" style="width:16px;height:16px"></i> Profile & Location</a>
                  ${window.auth.isAdmin() ? `<div class="popover-divider"></div><a href="${pageUrl('admin-dashboard.html')}" class="popover-item accent"><i data-lucide="shield" style="width:16px;height:16px"></i> Admin Dashboard</a>` : ''}
                  <div class="popover-divider"></div>
                  <button type="button" class="popover-item" id="logout-btn"><i data-lucide="log-out" style="width:16px;height:16px"></i> Sign Out</button>
                </div>
              </div>
            ` : `
              <a href="${pageUrl('login.html')}" class="btn btn-outline btn-sm">Sign In</a>
              <a href="${pageUrl('register.html')}" class="btn btn-primary btn-sm">Sign Up</a>
            `}

            <button type="button" class="icon-btn mobile-menu-toggle" id="mobile-menu-btn" aria-label="Menu">
              <i data-lucide="menu" style="width:18px;height:18px"></i>
            </button>
          </div>
        </div>
      </header>
    `;
  }

  function buildAdminNavbar(activeKey, user) {
    return `
      <header class="navbar">
        <div class="container navbar-inner">
          <a href="${pageUrl('admin-dashboard.html')}" class="brand">
            <span class="brand-mark"><i data-lucide="shield-check" style="width:20px;height:20px"></i></span>
            <span>BorrowBox <span style="font-weight:500;color:var(--text-secondary);font-size:0.95rem">Admin</span></span>
          </a>

          <nav class="nav-links" id="main-nav-links">
            <button type="button" class="nav-link ${activeKey === 'overview' ? 'active' : ''}" data-admin-tab="overview">Overview</button>
            <button type="button" class="nav-link ${activeKey === 'users' ? 'active' : ''}" data-admin-tab="users">Users</button>
            <button type="button" class="nav-link ${activeKey === 'products' ? 'active' : ''}" data-admin-tab="products">Products & Categories</button>
            <button type="button" class="nav-link ${activeKey === 'bookings' ? 'active' : ''}" data-admin-tab="bookings">Bookings</button>
            <button type="button" class="nav-link ${activeKey === 'disputes' ? 'active' : ''}" data-admin-tab="disputes">Disputes</button>
            <button type="button" class="nav-link ${activeKey === 'reports' ? 'active' : ''}" data-admin-tab="reports">Reports</button>
          </nav>

          <div class="nav-actions">
            <a href="${pageUrl('home.html')}" class="btn btn-outline btn-sm">Marketplace</a>
            <div class="dropdown-wrap">
              <button type="button" class="avatar-btn" id="profile-menu-btn">
                ${window.utils.renderAvatar(user, 32)}
                <span style="font-size:0.85rem;font-weight:600">${window.utils.escapeHtml(user ? user.fullName : 'Admin')}</span>
              </button>
              <div class="popover-menu" id="profile-popover">
                <div class="popover-header">
                  <strong>${window.utils.escapeHtml(user ? user.fullName : 'Admin')}</strong>
                  <span>Administrator</span>
                </div>
                <button type="button" class="popover-item" id="admin-logout-btn"><i data-lucide="log-out" style="width:16px;height:16px"></i> Sign Out</button>
              </div>
            </div>
            <button type="button" class="icon-btn mobile-menu-toggle" id="mobile-menu-btn"><i data-lucide="menu" style="width:18px;height:18px"></i></button>
          </div>
        </div>
      </header>
    `;
  }

  function bindEvents(isLoggedIn, isAdminPage) {
    const closeAllPopovers = () => {
      document.querySelectorAll('.popover-menu.open').forEach((el) => el.classList.remove('open'));
    };

    const catBtn = document.getElementById('categories-dropdown-btn');
    const catPop = document.getElementById('categories-popover');
    if (catBtn && catPop) {
      catBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        const isOpen = catPop.classList.contains('open');
        closeAllPopovers();
        if (!isOpen) catPop.classList.add('open');
      });
    }

    const bellBtn = document.getElementById('notif-bell-btn');
    const notifPop = document.getElementById('notif-popover');
    if (bellBtn && notifPop) {
      bellBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        const isOpen = notifPop.classList.contains('open');
        closeAllPopovers();
        if (!isOpen) {
          notifPop.classList.add('open');
          loadNotificationsPreview();
        }
      });
    }

    const profBtn = document.getElementById('profile-menu-btn');
    const profPop = document.getElementById('profile-popover');
    if (profBtn && profPop) {
      profBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        const isOpen = profPop.classList.contains('open');
        closeAllPopovers();
        if (!isOpen) profPop.classList.add('open');
      });
    }

    document.addEventListener('click', closeAllPopovers);

    const mobileBtn = document.getElementById('mobile-menu-btn');
    const navLinks = document.getElementById('main-nav-links');
    if (mobileBtn && navLinks) {
      mobileBtn.addEventListener('click', () => navLinks.classList.toggle('mobile-open'));
    }

    const switchHandler = () => {
      const next = window.auth.getActiveRole() === 'OWNER' ? 'BORROWER' : 'OWNER';
      window.auth.setActiveRole(next, true);
    };
    const roleBtn = document.getElementById('switch-role-btn');
    const popRoleBtn = document.getElementById('popover-switch-role');
    if (roleBtn) roleBtn.addEventListener('click', switchHandler);
    if (popRoleBtn) popRoleBtn.addEventListener('click', switchHandler);

    const logoutBtn = document.getElementById('logout-btn');
    if (logoutBtn) logoutBtn.addEventListener('click', () => window.auth.logout(false));

    const adminLogoutBtn = document.getElementById('admin-logout-btn');
    if (adminLogoutBtn) adminLogoutBtn.addEventListener('click', () => window.auth.logout(true));

    if (isAdminPage) {
      document.querySelectorAll('[data-admin-tab]').forEach((btn) => {
        btn.addEventListener('click', () => {
          if (typeof window.switchAdminTab === 'function') {
            window.switchAdminTab(btn.getAttribute('data-admin-tab'));
            document.querySelectorAll('[data-admin-tab]').forEach((b) => b.classList.remove('active'));
            btn.classList.add('active');
          }
        });
      });
    }
  }

  async function loadCategoriesPopover() {
    const listEl = document.getElementById('categories-popover-list');
    if (!listEl) return;
    try {
      const categories = await window.api.get('/categories');
      listEl.innerHTML = categories.map((c) => `
        <a href="${pageUrl('home.html')}?categoryId=${c.categoryId}" class="popover-item">
          <i data-lucide="${window.utils.escapeHtml(c.icon || 'box')}" style="width:16px;height:16px;color:var(--accent)"></i>
          <span>${window.utils.escapeHtml(c.categoryName)}</span>
        </a>
      `).join('');
      window.utils.renderIcons();
    } catch {
      listEl.innerHTML = '<div style="padding:10px;color:var(--text-secondary);font-size:0.85rem">Categories unavailable</div>';
    }
  }

  async function loadNotificationsPreview() {
    const badge = document.getElementById('notif-unread-badge');
    const listEl = document.getElementById('notif-popover-list');
    try {
      const countRes = await window.api.get('/notifications/unread-count');
      const count = countRes ? countRes.unreadCount : 0;
      if (badge) {
        badge.textContent = count > 99 ? '99+' : String(count);
        badge.style.display = count > 0 ? 'inline-flex' : 'none';
      }
      if (listEl) {
        const res = await window.api.get('/notifications?page=0&size=5');
        const items = (res && res.items) || [];
        if (!items.length) {
          listEl.innerHTML = '<div style="padding:16px;text-align:center;color:var(--text-secondary);font-size:0.85rem">No notifications yet</div>';
        } else {
          listEl.innerHTML = items.map((n) => `
            <a href="${pageUrl('notifications.html')}" class="popover-item" style="flex-direction:column;align-items:flex-start;gap:3px;${n.read ? '' : 'background:var(--bg-secondary)'}">
              <strong style="font-size:0.85rem">${window.utils.escapeHtml(n.title)}</strong>
              <span style="font-size:0.78rem;color:var(--text-secondary)">${window.utils.escapeHtml(n.message)}</span>
            </a>
          `).join('');
        }
      }
    } catch {
      // Non-blocking
    }
  }

  return { render, loadNotificationsPreview };
})();
