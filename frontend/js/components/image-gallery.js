// Reusable product image gallery component with thumbnail navigation & controls.
window.borrowBoxGallery = (function () {
  function init(container, images = [], title = 'Product') {
    if (!container) return;

    const list = Array.isArray(images) ? images : [];
    if (!list.length) {
      const fallbackUrl = window.utils.getProductFallbackImage({ title });
      container.innerHTML = `
        <div class="gallery-main">
          <img src="${window.utils.escapeHtml(fallbackUrl)}" alt="${window.utils.escapeHtml(title)}">
        </div>
      `;
      return;
    }

    let currentIdx = 0;
    const urls = list.map((img) => window.api.resolveAssetUrl(img.imageUrl));

    function renderGallery() {
      container.innerHTML = `
        <div class="gallery-main" id="gallery-main">
          <img src="${window.utils.escapeHtml(urls[currentIdx])}" id="main-product-img" alt="${window.utils.escapeHtml(title)}">
          ${urls.length > 1 ? `
            <button type="button" class="gallery-nav-btn prev" id="gallery-prev-btn" aria-label="Previous photo">
              <i data-lucide="chevron-left" style="width:18px;height:18px"></i>
            </button>
            <button type="button" class="gallery-nav-btn next" id="gallery-next-btn" aria-label="Next photo">
              <i data-lucide="chevron-right" style="width:18px;height:18px"></i>
            </button>
            <span class="gallery-counter">${currentIdx + 1} / ${urls.length}</span>
          ` : ''}
        </div>
        ${urls.length > 1 ? `
          <div class="gallery-thumbs">
            ${urls.map((u, idx) => `
              <button type="button" class="gallery-thumb ${idx === currentIdx ? 'active' : ''}" data-idx="${idx}" aria-label="Photo ${idx + 1}">
                <img src="${window.utils.escapeHtml(u)}" alt="Photo ${idx + 1}">
              </button>
            `).join('')}
          </div>
        ` : ''}
      `;
      window.utils.renderIcons();

      const prevBtn = container.querySelector('#gallery-prev-btn');
      const nextBtn = container.querySelector('#gallery-next-btn');
      if (prevBtn) {
        prevBtn.addEventListener('click', () => {
          currentIdx = (currentIdx - 1 + urls.length) % urls.length;
          renderGallery();
        });
      }
      if (nextBtn) {
        nextBtn.addEventListener('click', () => {
          currentIdx = (currentIdx + 1) % urls.length;
          renderGallery();
        });
      }
      container.querySelectorAll('.gallery-thumb').forEach((thumb) => {
        thumb.addEventListener('click', () => {
          currentIdx = Number(thumb.dataset.idx);
          renderGallery();
        });
      });
    }

    renderGallery();
  }

  return { init };
})();
