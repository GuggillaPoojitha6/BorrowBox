document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('notifications');

  const listEl = document.getElementById('notifications-list');

  async function loadNotifications() {
    listEl.innerHTML = '<div class="spinner-wrap"><div class="spinner"></div><span>Loading notifications...</span></div>';
    try {
      const [res, countRes] = await Promise.all([
        window.api.get('/notifications?page=0&size=40'),
        window.api.get('/notifications/unread-count')
      ]);
      const items = (res && res.items) || [];
      const unread = countRes ? countRes.unreadCount : 0;
      document.getElementById('notif-summary').textContent = `${unread} unread notification${unread === 1 ? '' : 's'}`;

      if (!items.length) {
        listEl.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="bell" style="width:26px;height:26px"></i></div>
            <h3>You're all caught up</h3>
            <p>Booking requests, approvals, cancellations, and dispute updates will appear here.</p>
          </div>
        `;
      } else {
        const isOwner = window.auth.getActiveRole() === 'OWNER';
        const bookingHref = isOwner ? 'booking-requests.html' : 'my-bookings.html';
        listEl.innerHTML = items.map((n) => {
          let targetHref = bookingHref;
          let targetLabel = 'Open Bookings';
          if (n.notificationType === 'NEW_MESSAGE') {
            targetHref = 'messages.html' + (n.referenceId ? '?conversationId=' + n.referenceId : '');
            targetLabel = 'Open Chat';
          } else if (n.notificationType === 'DISPUTE_UPDATE') {
            targetHref = 'disputes.html';
            targetLabel = 'View Disputes';
          }
          return `
            <div class="card" style="margin-bottom:12px;display:flex;justify-content:space-between;align-items:center;gap:14px;flex-wrap:wrap;${n.read ? '' : 'background:var(--bg-secondary);border-color:var(--accent)'}">
              <div style="flex:1;min-width:220px">
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
                  <strong>${window.utils.escapeHtml(n.title)}</strong>
                  ${n.read ? '<span class="badge badge-muted">Read</span>' : '<span class="badge badge-mint">Unread</span>'}
                </div>
                <p style="margin:6px 0 4px;font-size:0.92rem">${window.utils.escapeHtml(n.message)}</p>
                <span style="font-size:0.78rem;color:var(--text-secondary)">${window.utils.formatDateTime(n.createdAt)}</span>
              </div>
              <div style="display:flex;gap:8px;flex-wrap:wrap">
                <a href="${targetHref}" class="btn btn-mint btn-sm">${targetLabel}</a>
                ${!n.read ? `<button type="button" class="btn btn-outline btn-sm" onclick="window.markNotifRead(${n.notificationId})">Mark read</button>` : ''}
              </div>
            </div>
          `;
        }).join('');
      }
      window.utils.renderIcons();
      window.navbar.loadNotificationsPreview();
    } catch (err) {
      listEl.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  window.markNotifRead = async (id) => {
    try {
      await window.api.patch(`/notifications/${id}/read`);
      loadNotifications();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  };

  document.getElementById('mark-all-read-btn').addEventListener('click', async () => {
    try {
      await window.api.patch('/notifications/read-all');
      window.utils.showToast('All notifications marked as read');
      loadNotifications();
    } catch (err) {
      window.utils.showToast(err.message, 'error');
    }
  });

  await loadNotifications();
});
