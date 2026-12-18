// Single configurable API base URL and instant Dark-first theme persistence for BorrowBox.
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

  const THEME_KEY = 'bb_theme';
  function getTheme() {
    const saved = localStorage.getItem(THEME_KEY);
    return saved === 'light' ? 'light' : 'dark';
  }
  function applyTheme(theme) {
    const normalized = theme === 'light' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', normalized);
    localStorage.setItem(THEME_KEY, normalized);
    document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
      const isDark = normalized === 'dark';
      const iconName = isDark ? 'sun' : 'moon';
      const label = isDark ? 'Bright Mode' : 'Dark Mode';
      btn.setAttribute('title', 'Switch to ' + label);
      btn.setAttribute('aria-label', 'Switch to ' + label);
      if (btn.classList.contains('theme-switch-pill')) {
        btn.innerHTML = `<i data-lucide="${iconName}" style="width:16px;height:16px"></i><span class="theme-switch-label">${label}</span>`;
      } else {
        btn.innerHTML = `<i data-lucide="${iconName}" style="width:17px;height:17px"></i>`;
      }
    });
    if (window.lucide && typeof window.lucide.createIcons === 'function') {
      window.lucide.createIcons();
    }
    return normalized;
  }
  function toggleTheme() {
    return applyTheme(getTheme() === 'dark' ? 'light' : 'dark');
  }

  // Apply Dark Mode immediately by default before body paint
  document.documentElement.setAttribute('data-theme', getTheme());

  window.bbTheme = { get: getTheme, set: applyTheme, toggle: toggleTheme };
})();
