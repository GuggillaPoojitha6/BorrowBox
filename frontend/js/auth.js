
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

  function setSession(token, user, options = {}) {
    localStorage.setItem('bb_token', token);
    localStorage.setItem('bb_user', JSON.stringify(user));

    if (user && user.city && !localStorage.getItem('bb_city')) {
      localStorage.setItem('bb_city', user.city);
    }

    if (user && user.area && !localStorage.getItem('bb_area')) {
      localStorage.setItem('bb_area', user.area);
    }

    const isAdminUser = Boolean(user && Array.isArray(user.roles) && user.roles.includes('ADMIN'));
    if (options.adminPortal || isAdminUser) {
      localStorage.removeItem('bb_active_role');
    } else if (user && user.preferredRole) {
      localStorage.setItem('bb_active_role', user.preferredRole);
    } else {
      localStorage.removeItem('bb_active_role');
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
    return localStorage.getItem('bb_active_role') ||
      (u && u.preferredRole) ||
      'BORROWER';
  }

  async function setActiveRole(role, redirect = false) {
    localStorage.setItem('bb_active_role', role);

    if (isLoggedIn()) {
      try {
        const updated = await window.api.put('/users/location', {
          preferredRole: role
        });

        updateCachedUser(updated);
      } catch {
        // Non-blocking fallback.
      }
    }

    if (redirect) {
      window.location.href = pageUrl(
        role === 'OWNER' ? 'owner-dashboard.html' : 'home.html'
      );
    }
  }

  function getLocation() {
    const latitude = localStorage.getItem('bb_latitude');
    const longitude = localStorage.getItem('bb_longitude');

    return {
      city: localStorage.getItem('bb_city') || '',
      area: localStorage.getItem('bb_area') || '',
      latitude: latitude !== null ? Number(latitude) : null,
      longitude: longitude !== null ? Number(longitude) : null,
      done: localStorage.getItem('bb_location_done') === '1'
    };
  }

  async function saveLocation(city, area, latitude = null, longitude = null) {
    const hasCoordinates =
      latitude !== null &&
      longitude !== null &&
      Number.isFinite(Number(latitude)) &&
      Number.isFinite(Number(longitude)) &&
      Number(latitude) >= -90 &&
      Number(latitude) <= 90 &&
      Number(longitude) >= -180 &&
      Number(longitude) <= 180;

    const locationData = {
      city: city || '',
      area: area || '',
      latitude: hasCoordinates ? Number(latitude) : null,
      longitude: hasCoordinates ? Number(longitude) : null
    };

    // Save location locally.
    localStorage.setItem('bb_city', locationData.city);
    localStorage.setItem('bb_area', locationData.area);
    localStorage.setItem('bb_location_done', '1');

    if (hasCoordinates) {
      localStorage.setItem('bb_latitude', String(locationData.latitude));
      localStorage.setItem('bb_longitude', String(locationData.longitude));
    } else {
      localStorage.removeItem('bb_latitude');
      localStorage.removeItem('bb_longitude');
    }

    // Save location to backend for logged-in users.
    if (isLoggedIn()) {
      const updated = await window.api.put('/users/location', locationData);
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
      // Proceed with local cleanup even if token already expired.
    }

    localStorage.removeItem('bb_token');
    localStorage.removeItem('bb_user');
    localStorage.removeItem('bb_active_role');

    window.location.href = pageUrl(
      isAdminLogout ? 'admin-login.html' : 'login.html'
    );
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

  function isProfileComplete() {
    const user = getUser();
    if (!user) return false;
    const hasName = Boolean(user.fullName && user.fullName.trim().length >= 2);
    const hasMobile = Boolean(user.mobileNumber && user.mobileNumber.trim().length >= 7);
    const hasCity = Boolean((user.city && user.city.trim()) || (getLocation().city || '').trim());
    return hasName && hasMobile && hasCity;
  }

  function ensureProfileComplete(returnUrl) {
    if (!requireAuth()) return false;
    if (isProfileComplete()) return true;
    const target = returnUrl || window.location.href;
    window.location.href = pageUrl('profile.html') + '?complete=1&redirect=' + encodeURIComponent(target);
    return false;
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
    requireAdmin,
    isProfileComplete,
    ensureProfileComplete
  };
})();
