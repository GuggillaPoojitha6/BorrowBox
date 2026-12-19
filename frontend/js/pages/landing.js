document.addEventListener('DOMContentLoaded', async () => {
  window.bbTheme.set(window.bbTheme.get());
  document.querySelectorAll('[data-theme-toggle]').forEach((btn) => {
    btn.addEventListener('click', () => window.bbTheme.toggle());
  });

  const mobileBtn = document.getElementById('landing-mobile-btn');
  const mobileDrawer = document.getElementById('landing-mobile-drawer');
  if (mobileBtn && mobileDrawer) {
    mobileBtn.addEventListener('click', () => mobileDrawer.classList.toggle('open'));
  }

  // Update CTA links if visitor already holds a valid session
  const mobileAuthWrap = document.getElementById('landing-mobile-auth');
  if (window.auth.isLoggedIn()) {
    const user = window.auth.getUser();
    const isAdmin = user && Array.isArray(user.roles) && user.roles.includes('ADMIN');
    const target = isAdmin ? 'pages/admin-dashboard.html' : 'pages/role-select.html';
    const label = isAdmin ? 'Admin Console' : 'Choose Role / Workspace';
    const loginBtn = document.getElementById('landing-login-btn');
    const regBtn = document.getElementById('landing-register-btn');
    const heroPrimary = document.getElementById('hero-cta-primary');
    const heroLogin = document.getElementById('hero-cta-login');
    const bottomReg = document.getElementById('landing-bottom-register');
    if (loginBtn) { loginBtn.href = target; loginBtn.textContent = label; }
    if (regBtn) { regBtn.href = isAdmin ? 'pages/admin-dashboard.html' : 'pages/home.html'; regBtn.textContent = isAdmin ? 'Dashboard' : 'Explore Marketplace'; }
    if (heroPrimary) { heroPrimary.href = target; heroPrimary.textContent = label; }
    if (heroLogin) { heroLogin.href = isAdmin ? 'pages/admin-dashboard.html' : 'pages/home.html'; heroLogin.textContent = isAdmin ? 'Admin Console' : 'Open Explore'; }
    if (bottomReg) { bottomReg.href = target; bottomReg.textContent = label; }
    if (mobileAuthWrap) {
      mobileAuthWrap.innerHTML = `<a href="${target}" class="btn btn-primary btn-sm btn-pill">${label}</a>`;
    }
  }

  // FAQ accordion
  document.querySelectorAll('#faq-accordion .faq-trigger').forEach((trigger) => {
    trigger.addEventListener('click', () => {
      const item = trigger.closest('.faq-item');
      const isOpen = item.classList.contains('open');
      document.querySelectorAll('#faq-accordion .faq-item').forEach((el) => {
        el.classList.remove('open');
        const btn = el.querySelector('.faq-trigger');
        if (btn) btn.setAttribute('aria-expanded', 'false');
      });
      if (!isOpen) {
        item.classList.add('open');
        trigger.setAttribute('aria-expanded', 'true');
      }
    });
  });

  // Informational Category Overview ONLY (No product cards or inventory on landing page)
  const catGrid = document.getElementById('landing-categories-grid');
  if (catGrid) {
    try {
      const rawCats = await window.api.get('/categories');
      const categories = window.utils.sortCategoriesByPriority(rawCats || []);
      catGrid.innerHTML = categories.slice(0, 10).map((c) => {
        const thumb = window.utils.getCategoryImage(c);
        return `
          <div class="landing-cat-card">
            <img src="${window.utils.escapeHtml(thumb)}" alt="${window.utils.escapeHtml(c.categoryName)}" loading="lazy">
            <div>
              <strong>${window.utils.escapeHtml(c.categoryName)}</strong>
              <span>${window.utils.escapeHtml(c.description || 'Everyday peer-to-peer rental equipment')}</span>
            </div>
          </div>
        `;
      }).join('');
    } catch {
      const fallbackCategories = [
        { categoryName: 'Tools & Equipment', description: 'Cordless drills, power tool kits, ladders & DIY hardware' },
        { categoryName: 'Electronics & Gadgets', description: 'Laptops, 4K monitors, projectors & tech accessories' },
        { categoryName: 'Cameras & Photography', description: 'DSLR cameras, tripods, lenses & studio lighting' },
        { categoryName: 'Audio & Music', description: 'Speakers, condenser microphones & mixers' },
        { categoryName: 'Sports & Fitness', description: 'Dumbbells, bicycles & home fitness equipment' },
        { categoryName: 'Outdoor & Travel', description: 'Camping tents, backpacks & travel essentials' },
        { categoryName: 'Party & Event Equipment', description: 'Event lighting, sound gear & canopies' },
        { categoryName: 'Study & Office', description: 'Printers, ergonomic chairs & study desks' },
        { categoryName: 'Baby & Kids', description: 'Strollers, carriers & kids equipment' },
        { categoryName: 'Furniture & Home', description: 'Home furnishings & everyday appliances' }
      ];
      catGrid.innerHTML = fallbackCategories.map((c) => {
        const thumb = window.utils.getCategoryImage(c);
        return `
          <div class="landing-cat-card">
            <img src="${window.utils.escapeHtml(thumb)}" alt="${window.utils.escapeHtml(c.categoryName)}" loading="lazy">
            <div>
              <strong>${window.utils.escapeHtml(c.categoryName)}</strong>
              <span>${window.utils.escapeHtml(c.description)}</span>
            </div>
          </div>
        `;
      }).join('');
    }
  }

  window.utils.initScrollReveal();
  window.utils.initBackgroundParallax();
  window.utils.renderIcons();
});
