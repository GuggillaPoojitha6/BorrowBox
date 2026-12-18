document.addEventListener('DOMContentLoaded', async () => {
  await window.navbar.render('reviews');

  const params = new URLSearchParams(window.location.search);
  const currentUser = window.auth.getUser();
  const targetUserId = params.get('userId') || (currentUser && currentUser.userId);
  const bookingId = params.get('bookingId');

  if (bookingId && window.auth.isLoggedIn()) {
    document.getElementById('submit-review-card').style.display = 'block';
    document.getElementById('review-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const btn = document.getElementById('submit-review-btn');
      btn.disabled = true;
      try {
        await window.api.post('/reviews', {
          bookingId: Number(bookingId),
          rating: Number(document.getElementById('review-rating').value),
          comment: document.getElementById('review-comment').value.trim() || null
        });
        window.utils.showToast('Review submitted!');
        document.getElementById('submit-review-card').style.display = 'none';
        loadReviews();
      } catch (err) {
        window.utils.showToast(err.message, 'error');
        btn.disabled = false;
      }
    });
  }

  async function loadReviews() {
    if (!targetUserId) {
      document.getElementById('reviews-header-card').innerHTML = '<div class="alert alert-error">User ID not specified.</div>';
      return;
    }
    try {
      const data = await window.api.get(`/users/${targetUserId}/reviews`);
      document.getElementById('reviews-header-card').innerHTML = `
        <div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:16px">
          <div style="display:flex;align-items:center;gap:16px">
            ${window.utils.renderAvatar(data.user, 60)}
            <div>
              <h1 class="page-title" style="font-size:1.5rem">${window.utils.escapeHtml(data.user.fullName)}</h1>
              <div style="color:var(--text-secondary);font-size:0.9rem">
                ${data.user.city ? window.utils.escapeHtml(data.user.city) + ' • ' : ''}
                Member since ${window.utils.formatDate(data.user.createdAt)}
              </div>
            </div>
          </div>
          <div style="text-align:right">
            <div style="font-size:1.9rem;font-weight:800;color:var(--accent)">★ ${data.averageRating || 0}</div>
            <div style="font-size:0.86rem;color:var(--text-secondary)">${data.totalReviews} review${data.totalReviews === 1 ? '' : 's'}</div>
          </div>
        </div>
      `;

      const listEl = document.getElementById('reviews-list');
      if (!data.reviews || !data.reviews.length) {
        listEl.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="star" style="width:26px;height:26px"></i></div>
            <h3>No reviews yet</h3>
            <p>Reviews appear here after completed rentals.</p>
          </div>
        `;
      } else {
        listEl.innerHTML = data.reviews.map((r) => `
          <div class="card" style="margin-bottom:12px">
            <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px">
              <div style="display:flex;align-items:center;gap:10px">
                <strong>${window.utils.escapeHtml(r.reviewerName)}</strong>
                <span class="badge badge-mint">${'★'.repeat(r.rating)} (${r.rating}/5)</span>
              </div>
              <span style="font-size:0.82rem;color:var(--text-secondary)">${window.utils.formatDate(r.createdAt)}</span>
            </div>
            <div style="font-size:0.84rem;color:var(--text-secondary);margin-bottom:6px">Rental: ${window.utils.escapeHtml(r.productTitle)}</div>
            ${r.comment ? `<p style="margin:0">${window.utils.escapeHtml(r.comment)}</p>` : ''}
          </div>
        `).join('');
      }
      window.utils.renderIcons();
    } catch (err) {
      document.getElementById('reviews-header-card').innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  await loadReviews();
});
