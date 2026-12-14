document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('home');

  const grid = document.getElementById('favourites-grid');

  async function loadFavs() {
    grid.innerHTML = '<div class="spinner-wrap" style="grid-column:1/-1"><div class="spinner"></div><span>Loading favourites...</span></div>';
    try {
      const items = await window.api.get('/favourites');
      if (!items || !items.length) {
        grid.innerHTML = `
          <div class="empty-state" style="grid-column:1/-1">
            <div class="empty-state-icon"><i data-lucide="heart" style="width:26px;height:26px"></i></div>
            <h3>No favourites saved yet</h3>
            <p>Tap the heart icon on any product card to save it here.</p>
            <a href="home.html" class="btn btn-primary btn-sm">Explore Items</a>
          </div>
        `;
      } else {
        grid.innerHTML = items.map((p) => window.utils.renderProductCard(p)).join('');
      }
      window.utils.renderIcons();
    } catch (err) {
      grid.innerHTML = `<div class="alert alert-error" style="grid-column:1/-1">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  await loadFavs();
});
