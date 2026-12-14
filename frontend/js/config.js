// Single configurable API base URL for BorrowBox frontend-backend integration.
(function () {
  const defaultOrigin =
    window.location.protocol === 'http:' || window.location.protocol === 'https:'
      ? (window.location.port === '8080' ? window.location.origin : 'http://localhost:8080')
      : 'http://localhost:8080';

  const apiBase = localStorage.getItem('bb_api_base_url') || (defaultOrigin + '/api');

  window.BORROWBOX_CONFIG = {
    API_BASE_URL: apiBase.replace(/\/$/, ''),
    BACKEND_ORIGIN: apiBase.replace(/\/api\/?$/, '')
  };
})();
