// Authentication, session, location, and role-switching helpers.
window.auth = (function () {
  function pageUrl(pageName) {
    const inPages = window.location.pathname.includes('/pages/');
    return (inPages ? '' : 'pages/') + pageName;
  }

  function getToken() {
    return localStorage.getItem('bb_token');
  }

  function isLoggedIn() {
    return Boolean(getToken());
  }

  function getUser() {
    try {
      const raw = localStorage.getItem('bb_user');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function setSession(token, user) {
    localStorage.setItem('bb_token', token);
    localStorage.setItem('bb_user', JSON.stringify(user));
    if (user && user.city && !localStorage.getItem('bb_city')) {
      localStorage.setItem('bb_city', user.city);
    }
    if (user && user.area && !localStorage.getItem('bb_area')) {
      localStorage.setItem('bb_area', user.area);
    }
    if (user && user.preferredRole && !localStorage.getItem('bb_active_role')) {
      localStorage.setItem('bb_active_role', user.preferredRole);
    }
  }

  function updateCachedUser(user) {
    if (user) {
      localStorage.setItem('bb_user', JSON.stringify(user));
    }
  }

  function isAdmin() {
    const u = getUser();
    return Boolean(u && Array.isArray(u.roles) && u.roles.includes('ADMIN'));
  }

  function getActiveRole() {
    const u = getUser();
    return localStorage.getItem('bb_active_role') || (u && u.preferredRole) || 'BORROWER';
  }

  async function setActiveRole(role, redirect = false) {
    localStorage.setItem('bb_active_role', role);
    if (isLoggedIn()) {
      try {
        const updated = await window.api.put('/users/location', { preferredRole: role });
        updateCachedUser(updated);
      } catch {
        // Non-blocking fallback
      }
    }
    if (redirect) {
      window.location.href = pageUrl(role === 'OWNER' ? 'owner-dashboard.html' : 'home.html');
    }
  }

  function getLocation() {
    return {
      city: localStorage.getItem('bb_city') || '',
      area: localStorage.getItem('bb_area') || '',
      done: localStorage.getItem('bb_location_done') === '1'
    };
  }

  async function saveLocation(city, area) {
    localStorage.setItem('bb_city', city || '');
    localStorage.setItem('bb_area', area || '');
    localStorage.setItem('bb_location_done', '1');
    if (isLoggedIn()) {
      const updated = await window.api.put('/users/location', { city: city || '', area: area || '' });
      updateCachedUser(updated);
    }
  }

  function skipLocation() {
    localStorage.setItem('bb_location_done', '1');
  }

  async function refreshMe() {
    if (!isLoggedIn()) return null;
    try {
      const user = await window.api.get('/auth/me');
      updateCachedUser(user);
      return user;
    } catch {
      return null;
    }
  }

  async function logout(isAdminLogout = false) {
    try {
      if (isLoggedIn()) {
        await window.api.post('/auth/logout');
      }
    } catch {
      // Proceed with local cleanup even if token already expired
    }
    localStorage.removeItem('bb_token');
    localStorage.removeItem('bb_user');
    window.location.href = pageUrl(isAdminLogout ? 'admin-login.html' : 'login.html');
  }

  function requireAuth() {
    if (!isLoggedIn()) {
      window.location.href = pageUrl('login.html');
      return false;
    }
    return true;
  }

  function requireAdmin() {
    if (!isLoggedIn() || !isAdmin()) {
      window.location.href = pageUrl('admin-login.html');
      return false;
    }
    return true;
  }

  return {
    pageUrl,
    getToken,
    isLoggedIn,
    getUser,
    setSession,
    updateCachedUser,
    isAdmin,
    getActiveRole,
    setActiveRole,
    getLocation,
    saveLocation,
    skipLocation,
    refreshMe,
    logout,
    requireAuth,
    requireAdmin
  };
})();
