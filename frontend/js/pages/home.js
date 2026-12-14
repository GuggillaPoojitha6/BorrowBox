document.addEventListener('DOMContentLoaded', async () => {
  await window.navbar.render('home');

  const params = new URLSearchParams(window.location.search);
  const loc = window.auth.getLocation();

  const state = {
    q: params.get('q') || '',
    city: params.get('city') !== null ? params.get('city') : (loc.city || ''),
    categoryId: params.get('categoryId') || '',
    minPrice: '',
    maxPrice: '',
    condition: '',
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
  const sortSelect = document.getElementById('filter-sort');

  cityInput.value = state.city;
  qInput.value = state.q;
  const todayStr = new Date().toISOString().split('T')[0];
  startInput.min = todayStr;
  endInput.min = todayStr;

  async function loadCategories() {
    const strip = document.getElementById('category-strip');
    try {
      const categories = await window.api.get('/categories');
      const allBtn = `
        <button type="button" class="category-pill ${!state.categoryId ? 'active' : ''}" data-cat="">
          <i data-lucide="sparkles" style="width:20px;height:20px"></i>
          <span>All Items</span>
        </button>
      `;
      const catBtns = categories.map((c) => `
        <button type="button" class="category-pill ${String(state.categoryId) === String(c.categoryId) ? 'active' : ''}" data-cat="${c.categoryId}">
          <i data-lucide="${window.utils.escapeHtml(c.icon || 'box')}" style="width:20px;height:20px"></i>
          <span>${window.utils.escapeHtml(c.categoryName)}</span>
        </button>
      `).join('');
      strip.innerHTML = allBtn + catBtns;
      window.utils.renderIcons();

      strip.querySelectorAll('.category-pill').forEach((btn) => {
        btn.addEventListener('click', () => {
          strip.querySelectorAll('.category-pill').forEach((b) => b.classList.remove('active'));
          btn.classList.add('active');
          state.categoryId = btn.dataset.cat;
          fetchProducts(true);
        });
      });
    } catch {
      strip.innerHTML = '';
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
      container.innerHTML = '<div class="spinner-wrap" style="grid-column:1/-1"><div class="spinner"></div><span>Finding items...</span></div>';
    }

    const qs = new URLSearchParams();
    if (state.q) qs.set('q', state.q);
    if (state.city) qs.set('city', state.city);
    if (state.categoryId) qs.set('categoryId', state.categoryId);
    if (state.minPrice) qs.set('minPrice', state.minPrice);
    if (state.maxPrice) qs.set('maxPrice', state.maxPrice);
    if (state.condition) qs.set('condition', state.condition);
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
        ? `Available items in ${state.city}`
        : 'Available items across all cities';
      countEl.textContent = `${data.totalElements} listing${data.totalElements === 1 ? '' : 's'} found`;

      if (!state.items.length) {
        container.innerHTML = `
          <div class="empty-state" style="grid-column:1/-1">
            <div class="empty-state-icon"><i data-lucide="package-search" style="width:28px;height:28px"></i></div>
            <h3>No items match your filters</h3>
            <p>Try clearing your city or price filters, or list an item of your own to share with neighbours.</p>
            <button type="button" class="btn btn-mint" id="empty-reset-btn">Show All Listings</button>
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
    state.startDate = '';
    state.endDate = '';
    state.sort = 'newest';
    cityInput.value = '';
    qInput.value = '';
    startInput.value = '';
    endInput.value = '';
    minInput.value = '';
    maxInput.value = '';
    condSelect.value = '';
    sortSelect.value = 'newest';
    document.querySelectorAll('.category-pill').forEach((b) => {
      b.classList.toggle('active', b.dataset.cat === '');
    });
    fetchProducts(true);
  }

  document.getElementById('search-form').addEventListener('submit', (e) => {
    e.preventDefault();
    state.city = cityInput.value.trim();
    state.q = qInput.value.trim();
    state.startDate = startInput.value;
    state.endDate = endInput.value;
    if ((state.startDate && !state.endDate) || (!state.startDate && state.endDate)) {
      window.utils.showToast('Please select both check-in and checkout dates', 'error');
      return;
    }
    fetchProducts(true);
  });

  [minInput, maxInput, condSelect, sortSelect].forEach((el) => {
    el.addEventListener('change', () => {
      state.minPrice = minInput.value;
      state.maxPrice = maxInput.value;
      state.condition = condSelect.value;
      state.sort = sortSelect.value;
      fetchProducts(true);
    });
  });

  document.getElementById('reset-filters-btn').addEventListener('click', resetFilters);
  document.getElementById('load-more-btn').addEventListener('click', () => {
    state.page += 1;
    fetchProducts(false);
  });

  await loadCategories();
  await fetchProducts(true);
});
