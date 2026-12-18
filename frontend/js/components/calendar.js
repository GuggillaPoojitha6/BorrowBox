// Interactive availability & rental date-range calendar component.
window.borrowBoxCalendar = (function () {
  function toIsoDate(d) {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  function create(container, options = {}) {
    if (!container) return null;

    const bookedRanges = Array.isArray(options.bookedRanges) ? options.bookedRanges : [];
    const ownerWindows = Array.isArray(options.ownerWindows) ? options.ownerWindows : [];
    const onSelectRange = typeof options.onSelectRange === 'function' ? options.onSelectRange : () => {};

    const openWindows = ownerWindows.filter((w) => w.available);
    const blockedWindows = ownerWindows.filter((w) => !w.available);

    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const todayStr = toIsoDate(today);

    let viewYear = today.getFullYear();
    let viewMonth = today.getMonth();
    let startStr = options.startDate || '';
    let endStr = options.endDate || '';

    function isBooked(dateStr) {
      // Backend overlap rule: booking [startDate, endDate) reserves nights startDate <= d < endDate,
      // and inclusive display shows bookedRanges; treat startDate <= d < endDate as booked.
      return bookedRanges.some((r) => dateStr >= r.startDate && dateStr < r.endDate);
    }

    function isBlocked(dateStr) {
      return blockedWindows.some((w) => {
        if (w.startDate === w.endDate) return dateStr === w.startDate;
        return dateStr >= w.startDate && dateStr <= w.endDate;
      });
    }

    function isOutsideOpenWindows(dateStr) {
      if (!openWindows.length) return false;
      return !openWindows.some((w) => dateStr >= w.startDate && dateStr <= w.endDate);
    }

    function hasBlockedBetween(s, e) {
      const cur = new Date(s + 'T00:00:00');
      const end = new Date(e + 'T00:00:00');
      while (cur < end) {
        const ds = toIsoDate(cur);
        if (isBooked(ds) || isBlocked(ds) || isOutsideOpenWindows(ds)) {
          return true;
        }
        cur.setDate(cur.getDate() + 1);
      }
      return false;
    }

    function render() {
      const firstDay = new Date(viewYear, viewMonth, 1);
      const monthLabel = firstDay.toLocaleDateString('en-IN', { month: 'long', year: 'numeric' });
      const startWeekday = firstDay.getDay();
      const daysInMonth = new Date(viewYear, viewMonth + 1, 0).getDate();

      let cellsHtml = '';
      for (let i = 0; i < startWeekday; i++) {
        cellsHtml += '<span></span>';
      }

      for (let day = 1; day <= daysInMonth; day++) {
        const dt = new Date(viewYear, viewMonth, day);
        const ds = toIsoDate(dt);
        const past = ds < todayStr;
        const booked = isBooked(ds);
        const blocked = isBlocked(ds);
        const outside = isOutsideOpenWindows(ds);
        const disabled = past || booked || blocked || outside;

        let cls = 'bb-cal-day';
        if (booked) cls += ' booked';
        else if (blocked) cls += ' blocked';
        else if (past || outside) cls += ' disabled';

        if (!disabled || ds === endStr) {
          if (ds === startStr || ds === endStr) cls += ' selected';
          else if (startStr && endStr && ds > startStr && ds < endStr) cls += ' in-range';
        }

        const title = booked
          ? 'Already booked'
          : (blocked ? 'Blocked by owner' : (outside ? 'Outside owner availability' : ds));

        cellsHtml += `<button type="button" class="${cls}" data-date="${ds}" title="${title}" ${disabled ? 'disabled' : ''}>${day}</button>`;
      }

      container.innerHTML = `
        <div class="bb-cal">
          <div class="bb-cal-header">
            <button type="button" class="bb-cal-nav" id="bb-cal-prev" aria-label="Previous month">
              <i data-lucide="chevron-left" style="width:16px;height:16px"></i>
            </button>
            <div class="bb-cal-title">${monthLabel}</div>
            <button type="button" class="bb-cal-nav" id="bb-cal-next" aria-label="Next month">
              <i data-lucide="chevron-right" style="width:16px;height:16px"></i>
            </button>
          </div>
          <div class="bb-cal-weekdays">
            <span>Su</span><span>Mo</span><span>Tu</span><span>We</span><span>Th</span><span>Fr</span><span>Sa</span>
          </div>
          <div class="bb-cal-grid">${cellsHtml}</div>
          <div class="bb-cal-legend">
            <span><span class="bb-cal-dot" style="background:var(--accent)"></span>Selected</span>
            <span><span class="bb-cal-dot" style="background:#FDECEC;border:1px solid #F5C2C0"></span>Booked</span>
            <span><span class="bb-cal-dot" style="background:var(--bg-secondary);border:1px solid var(--border)"></span>Unavailable</span>
          </div>
        </div>
      `;

      window.utils.renderIcons();

      container.querySelector('#bb-cal-prev').addEventListener('click', () => {
        viewMonth -= 1;
        if (viewMonth < 0) {
          viewMonth = 11;
          viewYear -= 1;
        }
        render();
      });

      container.querySelector('#bb-cal-next').addEventListener('click', () => {
        viewMonth += 1;
        if (viewMonth > 11) {
          viewMonth = 0;
          viewYear += 1;
        }
        render();
      });

      container.querySelectorAll('.bb-cal-day[data-date]').forEach((btn) => {
        btn.addEventListener('click', () => {
          const clicked = btn.dataset.date;
          if (!startStr || (startStr && endStr)) {
            startStr = clicked;
            endStr = '';
            render();
            onSelectRange(startStr, endStr);
            return;
          }
          if (clicked <= startStr) {
            startStr = clicked;
            endStr = '';
            render();
            onSelectRange(startStr, endStr);
            return;
          }
          if (hasBlockedBetween(startStr, clicked)) {
            window.utils.showToast('Selected range overlaps booked or unavailable dates', 'error');
            startStr = clicked;
            endStr = '';
            render();
            onSelectRange(startStr, endStr);
            return;
          }
          endStr = clicked;
          render();
          onSelectRange(startStr, endStr);
        });
      });
    }

    function setRange(s, e) {
      startStr = s || '';
      endStr = e || '';
      if (startStr) {
        const d = new Date(startStr + 'T00:00:00');
        if (!isNaN(d.getTime())) {
          viewYear = d.getFullYear();
          viewMonth = d.getMonth();
        }
      }
      render();
    }

    render();
    return { setRange, render };
  }

  return { create };
})();
