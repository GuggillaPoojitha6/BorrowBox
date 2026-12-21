// Centralized Fetch API client with JWT injection and consistent error handling.
window.api = (function () {
  function getBaseUrl() {
    return window.BORROWBOX_CONFIG.API_BASE_URL;
  }

  function getToken() {
    return localStorage.getItem('bb_token');
  }

  function resolveAssetUrl(path) {
    if (!path) return '';
    if (path.startsWith('http://') || path.startsWith('https://') || path.startsWith('data:')) {
      return path;
    }
    return window.BORROWBOX_CONFIG.BACKEND_ORIGIN + (path.startsWith('/') ? path : '/' + path);
  }

  async function request(endpoint, options = {}) {
    const url = endpoint.startsWith('http') ? endpoint : getBaseUrl() + endpoint;
    const headers = Object.assign({}, options.headers || {});
    const token = getToken();

    if (token) {
      headers['Authorization'] = 'Bearer ' + token;
    }

    if (!(options.body instanceof FormData) && options.body !== undefined && !headers['Content-Type']) {
      headers['Content-Type'] = 'application/json';
    }

    
let response;
const maxAttempts = 7;
const retryableRequest =
  options.method === 'GET' ||
  endpoint.includes('/auth/login') ||
  endpoint.includes('/auth/admin/login');

for (let attempt = 1; attempt <= maxAttempts; attempt++) {
  try {
    response = await fetch(url, Object.assign({}, options, { headers }));

    // Render may return a temporary error while starting.
    if (
      retryableRequest &&
      [502, 503, 504].includes(response.status) &&
      attempt < maxAttempts
    ) {
      await new Promise(resolve => setTimeout(resolve, 10000));
      continue;
    }

    break;
  } catch (networkErr) {
    if (!retryableRequest || attempt === maxAttempts) {
      throw new Error(
        'Unable to connect to BorrowBox backend. Render may be sleeping or unavailable. Please try again.'
      );
    }

    await new Promise(resolve => setTimeout(resolve, 10000));
  }
}


    let payload = null;
    const contentType = response.headers.get('content-type') || '';
    if (contentType.includes('application/json')) {
      payload = await response.json().catch(() => null);
    }

    if (response.status === 401) {
      const isAuthEndpoint = endpoint.includes('/auth/login') || endpoint.includes('/auth/register') || endpoint.includes('/auth/admin/login');
      if (!isAuthEndpoint && token) {
        localStorage.removeItem('bb_token');
        localStorage.removeItem('bb_user');
        localStorage.removeItem('bb_active_role');
        if (!window.location.pathname.endsWith('login.html') && !window.location.pathname.endsWith('admin-login.html')) {
          const prefix = window.location.pathname.includes('/pages/') ? '' : 'pages/';
          const target = window.location.pathname.includes('admin-') ? 'admin-login.html?expired=1' : 'login.html?expired=1';
          window.location.href = prefix + target;
        }
      }
      throw new Error((payload && payload.message) || 'Authentication required');
    }

    if (!response.ok || (payload && payload.success === false)) {
      let errMsg = (payload && payload.message) || ('Request failed (' + response.status + ')');
      if (payload && payload.errors && typeof payload.errors === 'object') {
        const fieldMsgs = Object.values(payload.errors).filter(Boolean);
        if (fieldMsgs.length) {
          errMsg = fieldMsgs.join(' • ');
        }
      }
      const err = new Error(errMsg);
      err.status = response.status;
      err.errors = payload && payload.errors ? payload.errors : null;
      throw err;
    }

    return payload ? payload.data : null;
  }

  return {
    resolveAssetUrl,
    get: (ep) => request(ep, { method: 'GET' }),
    post: (ep, body) => request(ep, { method: 'POST', body: body !== undefined ? JSON.stringify(body) : undefined }),
    put: (ep, body) => request(ep, { method: 'PUT', body: body !== undefined ? JSON.stringify(body) : undefined }),
    patch: (ep, body) => request(ep, { method: 'PATCH', body: body !== undefined ? JSON.stringify(body) : undefined }),
    delete: (ep) => request(ep, { method: 'DELETE' }),
    upload: (ep, formData, method = 'POST') => request(ep, { method, body: formData })
  };
})();
