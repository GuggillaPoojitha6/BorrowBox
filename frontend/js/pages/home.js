document.addEventListener('DOMContentLoaded', async () => {
  const params = new URLSearchParams(window.location.search);
  const loc = window.auth.getLocation();

  const state = {
    q: params.get('q') || '',
    city: params.get('city') !== null ? params.get('city') : (loc.city || ''),
    categoryId: params.get('categoryId') || '',
    minPrice: '',
    maxPrice: '',
    condition: '',
    pricingPeriod: '',
    startDate: '',
    endDate: '',
    sort: 'newest',
    page: 0,
    size: 12,
    items: []
  };

  const cityInput = document.getElementById('search-city');
  const qInput = document.getElementById('search-q');
  const startInput = document.getElementById('search-start');
  const endInput = document.getElementById('search-end');
  const minInput = document.getElementById('filter-min-price');
  const maxInput = document.getElementById('filter-max-price');
  const condSelect = document.getElementById('filter-condition');
  const periodSelect = document.getElementById('filter-period');
  const sortSelect = document.getElementById('filter-sort');

  cityInput.value = state.city;
  qInput.value = state.q;
  const todayStr = new Date().toISOString().split('T')[0];
  startInput.min = todayStr;
  endInput.min = todayStr;

  const heroCityBadge = document.getElementById('hero-city-badge');
  if (heroCityBadge && (state.city || loc.area)) {
    heroCityBadge.textContent = loc.area && state.city ? `${loc.area}, ${state.city}` : (state.city || 'All Cities');
  }

  function syncNavCategoryActive() {
    document.querySelectorAll('#nav-category-strip .category-thumb-pill').forEach((btn) => {
      btn.classList.toggle('active', String(btn.dataset.cat) === String(state.categoryId));
    });
  }

  await window.navbar.render('home', {
    showCategoryBar: true,
    selectedCategoryId: state.categoryId,
    onCategorySelect: (catId) => {
      state.categoryId = catId;
      fetchProducts(true);
      const exploreEl = document.getElementById('explore');
      if (exploreEl) exploreEl.scrollIntoView({ behavior: 'smooth', block: 'start' });
    },
    onCompactSearch: ({ city, q }) => {
      state.city = city;
      state.q = q;
      cityInput.value = city;
      qInput.value = q;
      fetchProducts(true);
      const exploreEl = document.getElementById('explore');
      if (exploreEl) exploreEl.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  });

  // Keep Row 1 compact search inputs synced
  const navCity = document.getElementById('nav-search-city');
  const navQ = document.getElementById('nav-search-q');
  if (navCity) navCity.value = state.city;
  if (navQ) navQ.value = state.q;

  async function loadFeaturedAndNearby() {
    const featuredWrap = document.getElementById('featured-container');
    const featuredSection = document.getElementById('featured-section');
    const nearbyWrap = document.getElementById('nearby-container');
    const nearbySection = document.getElementById('nearby-section');
    const nearbyHeading = document.getElementById('nearby-heading');

    featuredWrap.innerHTML = window.utils.renderProductSkeletons(4);

    try {
      const allRes = await window.api.get('/products?sort=newest&page=0&size=12');
      const allItems = (allRes && allRes.items) || [];

      const prioritized = [...allItems].sort((a, b) => {
        const pa = window.utils.getCategoryPriority(a.category && a.category.categoryName);
        const pb = window.utils.getCategoryPriority(b.category && b.category.categoryName);
        return pa - pb;
      }).slice(0, 4);

      if (prioritized.length) {
        featuredSection.style.display = 'block';
        featuredWrap.innerHTML = prioritized.map((p) => window.utils.renderProductCard(p)).join('');
      } else {
        featuredSection.style.display = 'none';
      }

      const activeCity = state.city || loc.city || '';
      if (activeCity) {
        const nearbyRes = await window.api.get('/products?city=' + encodeURIComponent(activeCity) + '&sort=newest&page=0&size=4');
        const nearbyItems = (nearbyRes && nearbyRes.items) || [];
        if (nearbyItems.length) {
          nearbySection.style.display = 'block';
          if (nearbyHeading) nearbyHeading.textContent = `Popular Nearby in ${activeCity}`;
          nearbyWrap.innerHTML = nearbyItems.map((p) => window.utils.renderProductCard(p)).join('');
        } else {
          nearbySection.style.display = 'none';
        }
      } else {
        nearbySection.style.display = 'none';
      }

      window.utils.renderIcons();
    } catch {
      featuredSection.style.display = 'none';
      nearbySection.style.display = 'none';
    }
  }

  async function fetchProducts(reset = true) {
    const container = document.getElementById('products-container');
    const loadMoreWrap = document.getElementById('load-more-wrap');
    const countEl = document.getElementById('results-count');
    const headingEl = document.getElementById('results-heading');

    if (reset) {
      state.page = 0;
      state.items = [];
      container.innerHTML = window.utils.renderProductSkeletons(8);
    }

    const qs = new URLSearchParams();
    if (state.q) qs.set('q', state.q);
    if (state.city) qs.set('city', state.city);
    if (state.categoryId) qs.set('categoryId', state.categoryId);
    if (state.minPrice) qs.set('minPrice', state.minPrice);
    if (state.maxPrice) qs.set('maxPrice', state.maxPrice);
    if (state.condition) qs.set('condition', state.condition);
    if (state.pricingPeriod) qs.set('pricingPeriod', state.pricingPeriod);
    if (state.startDate && state.endDate) {
      qs.set('startDate', state.startDate);
      qs.set('endDate', state.endDate);
    }
    qs.set('sort', state.sort);
    qs.set('page', String(state.page));
    qs.set('size', String(state.size));

    try {
      const data = await window.api.get('/products?' + qs.toString());
      const newItems = (data && data.items) || [];
      state.items = reset ? newItems : state.items.concat(newItems);

      headingEl.textContent = state.city
        ? `Recently Added & Available in ${state.city}`
        : 'Recently Added Products';
      const total = Number(data.totalElements || 0);
      countEl.textContent = `${total} listing${total === 1 ? '' : 's'} found`;

      if (!state.items.length) {
        const emptyImg = window.utils.assetPrefix() + 'images/illustrations/hero-marketplace.svg';
        container.innerHTML = `
          <div class="empty-state" style="grid-column:1/-1">
            <img src="${window.utils.escapeHtml(emptyImg)}" alt="No matching rentals">
            <h3>No items match your filters</h3>
            <p>Try clearing your city or price filters to explore tools, cameras, electronics, and equipment.</p>
            <button type="button" class="btn btn-mint btn-pill" id="empty-reset-btn">Show All Listings</button>
          </div>
        `;
        document.getElementById('empty-reset-btn').addEventListener('click', resetFilters);
        loadMoreWrap.style.display = 'none';
      } else {
        container.innerHTML = state.items.map((p) => window.utils.renderProductCard(p)).join('');
        loadMoreWrap.style.display = data.hasNext ? 'block' : 'none';
      }
      window.utils.renderIcons();
    } catch (err) {
      container.innerHTML = `<div class="alert alert-error" style="grid-column:1/-1">${window.utils.escapeHtml(err.message)}</div>`;
      loadMoreWrap.style.display = 'none';
    }
  }

  function resetFilters() {
    state.q = '';
    state.city = '';
    state.categoryId = '';
    state.minPrice = '';
    state.maxPrice = '';
    state.condition = '';
    state.pricingPeriod = '';
    state.startDate = '';
    state.endDate = '';
    state.sort = 'newest';
    cityInput.value = '';
    qInput.value = '';
    if (navCity) navCity.value = '';
    if (navQ) navQ.value = '';
    startInput.value = '';
    endInput.value = '';
    minInput.value = '';
    maxInput.value = '';
    condSelect.value = '';
    if (periodSelect) periodSelect.value = '';
    sortSelect.value = 'newest';
    syncNavCategoryActive();
    fetchProducts(true);
  }

  document.getElementById('search-form').addEventListener('submit', (e) => {
    e.preventDefault();
    state.city = cityInput.value.trim();
    state.q = qInput.value.trim();
    if (navCity) navCity.value = state.city;
    if (navQ) navQ.value = state.q;
    state.startDate = startInput.value;
    state.endDate = endInput.value;
    if ((state.startDate && !state.endDate) || (!state.startDate && state.endDate)) {
      window.utils.showToast('Please select both check-in and checkout dates', 'error');
      return;
    }
    if (state.startDate && state.endDate && state.endDate <= state.startDate) {
      window.utils.showToast('Checkout date must be after check-in date', 'error');
      return;
    }
    fetchProducts(true);
    const exploreEl = document.getElementById('explore');
    if (exploreEl) exploreEl.scrollIntoView({ behavior: 'smooth', block: 'start' });
  });

  [minInput, maxInput, condSelect, periodSelect, sortSelect].filter(Boolean).forEach((el) => {
    el.addEventListener('change', () => {
      state.minPrice = minInput.value;
      state.maxPrice = maxInput.value;
      state.condition = condSelect.value;
      state.pricingPeriod = periodSelect ? periodSelect.value : '';
      state.sort = sortSelect.value;
      if (state.minPrice && state.maxPrice && Number(state.minPrice) > Number(state.maxPrice)) {
        window.utils.showToast('Min price cannot exceed max price', 'error');
        return;
      }
      fetchProducts(true);
    });
  });

  document.getElementById('reset-filters-btn').addEventListener('click', resetFilters);
  document.getElementById('load-more-btn').addEventListener('click', () => {
    state.page += 1;
    fetchProducts(false);
  });

  window.utils.initScrollReveal();
  window.utils.initBackgroundParallax();
  await Promise.all([loadFeaturedAndNearby(), fetchProducts(true)]);
});
