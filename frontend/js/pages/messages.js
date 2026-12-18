document.addEventListener('DOMContentLoaded', async () => {
  if (!window.auth.requireAuth()) return;
  await window.navbar.render('messages');

  const root = document.getElementById('messages-root');
  const currentUser = window.auth.getUser();
  const params = new URLSearchParams(window.location.search);
  let activeConvId = params.get('conversationId') ? Number(params.get('conversationId')) : null;
  let conversations = [];

  async function loadConversations() {
    try {
      conversations = await window.api.get('/conversations') || [];
      if (!conversations.length) {
        root.innerHTML = `
          <div class="empty-state">
            <div class="empty-state-icon"><i data-lucide="message-circle" style="width:28px;height:28px"></i></div>
            <h3>No conversations yet</h3>
            <p>Message an owner from any product page or message a counterparty from your bookings.</p>
            <a href="home.html" class="btn btn-primary btn-sm">Explore Items</a>
          </div>
        `;
        window.utils.renderIcons();
        return;
      }

      if (!activeConvId || !conversations.some((c) => c.conversationId === activeConvId)) {
        activeConvId = conversations[0].conversationId;
      }

      renderShell();
      await loadMessages(activeConvId);
    } catch (err) {
      root.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  function getCounterparty(conv) {
    if (!currentUser) return conv.owner;
    return conv.owner && conv.owner.userId === currentUser.userId ? conv.borrower : conv.owner;
  }

  function renderShell() {
    const activeConv = conversations.find((c) => c.conversationId === activeConvId);
    const other = activeConv ? getCounterparty(activeConv) : null;

    root.innerHTML = `
      <div class="messages-shell">
        <div class="conv-list" id="conv-list">
          ${conversations.map((c) => {
            const party = getCounterparty(c);
            const activeCls = c.conversationId === activeConvId ? 'active' : '';
            return `
              <button type="button" class="conv-item ${activeCls}" data-conv-id="${c.conversationId}">
                ${window.utils.renderAvatar(party, 40)}
                <div style="flex:1;min-width:0">
                  <div style="display:flex;justify-content:space-between;align-items:center;gap:6px">
                    <strong style="font-size:0.9rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${window.utils.escapeHtml(party ? party.fullName : 'Member')}</strong>
                    ${c.unreadCount > 0 ? `<span class="badge badge-mint">${c.unreadCount}</span>` : ''}
                  </div>
                  <div style="font-size:0.78rem;color:var(--accent);font-weight:600;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">
                    ${window.utils.escapeHtml(c.itemTitle || '')}
                  </div>
                  <div style="font-size:0.78rem;color:var(--text-secondary);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;margin-top:2px">
                    ${window.utils.escapeHtml(c.lastMessage || 'No messages yet')}
                  </div>
                </div>
              </button>
            `;
          }).join('')}
        </div>

        <div class="chat-panel">
          <div class="chat-header">
            <div style="display:flex;align-items:center;gap:12px;min-width:0">
              ${other ? window.utils.renderAvatar(other, 38) : ''}
              <div style="min-width:0">
                <strong style="display:block;font-size:0.98rem">${window.utils.escapeHtml(other ? other.fullName : '')}</strong>
                <span style="font-size:0.8rem;color:var(--text-secondary)">
                  ${window.utils.escapeHtml(activeConv ? activeConv.itemTitle : '')}
                  ${activeConv && activeConv.bookingId ? ` • Booking #${activeConv.bookingId}` : ''}
                </span>
              </div>
            </div>
            ${activeConv ? `<a href="product-details.html?id=${activeConv.itemId}" class="btn btn-outline btn-sm">View Item</a>` : ''}
          </div>

          <div class="chat-messages" id="chat-messages">
            <div class="spinner-wrap"><div class="spinner"></div><span>Loading messages...</span></div>
          </div>

          <form class="chat-compose" id="chat-compose-form">
            <input class="form-control" id="chat-input" type="text" required maxlength="2000" placeholder="Write a message about meetup, condition, or dates...">
            <button type="submit" class="btn btn-primary" id="chat-send-btn">
              <i data-lucide="send" style="width:16px;height:16px"></i> Send
            </button>
          </form>
        </div>
      </div>
    `;

    window.utils.renderIcons();

    document.querySelectorAll('.conv-item').forEach((btn) => {
      btn.addEventListener('click', async () => {
        activeConvId = Number(btn.dataset.convId);
        renderShell();
        await loadMessages(activeConvId);
      });
    });

    document.getElementById('chat-compose-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const input = document.getElementById('chat-input');
      const sendBtn = document.getElementById('chat-send-btn');
      const content = input.value.trim();
      if (!content || !activeConvId) return;

      sendBtn.disabled = true;
      try {
        await window.api.post(`/conversations/${activeConvId}/messages`, { content });
        input.value = '';
        await loadMessages(activeConvId);
        // Refresh sidebar preview silently
        conversations = await window.api.get('/conversations') || conversations;
        const activeBtn = document.querySelector(`.conv-item[data-conv-id="${activeConvId}"]`);
        if (activeBtn) {
          const updated = conversations.find((c) => c.conversationId === activeConvId);
          if (updated) {
            const divs = activeBtn.querySelectorAll('div');
            if (divs.length) divs[divs.length - 1].textContent = updated.lastMessage || '';
          }
        }
      } catch (err) {
        window.utils.showToast(err.message, 'error');
      } finally {
        sendBtn.disabled = false;
        input.focus();
      }
    });
  }

  async function loadMessages(convId) {
    const msgList = document.getElementById('chat-messages');
    if (!msgList) return;
    try {
      const msgs = await window.api.get(`/conversations/${convId}/messages`) || [];
      if (!msgs.length) {
        msgList.innerHTML = '<div style="margin:auto;color:var(--text-secondary);font-size:0.9rem">No messages yet. Say hello to start coordinating!</div>';
      } else {
        msgList.innerHTML = msgs.map((m) => {
          const isMine = currentUser && m.senderId === currentUser.userId;
          return `
            <div class="chat-bubble ${isMine ? 'mine' : 'theirs'}">
              <div>${window.utils.escapeHtml(m.content)}</div>
              <div class="chat-meta">${window.utils.escapeHtml(isMine ? 'You' : m.senderName)} • ${window.utils.formatDateTime(m.createdAt)}</div>
            </div>
          `;
        }).join('');
        msgList.scrollTop = msgList.scrollHeight;
      }
    } catch (err) {
      msgList.innerHTML = `<div class="alert alert-error">${window.utils.escapeHtml(err.message)}</div>`;
    }
  }

  await loadConversations();
});
