/*
 * Reads the layout of the caption grid (#caption-grid) and the gantt (#gantt)
 * next to it for CaptionGridIT. Added as an init script to the page. snapshot()
 * is parsed into LayoutSnapshot.java and checked in CaptionGridLayoutChecks.java;
 * isStable() and scrolledToBottom() are used for waiting.
 */
window.__layoutSnapshot = (() => {
  function parts() {
    const grid = document.querySelector('#caption-grid');
    const gantt = document.querySelector('#gantt');
    const timeline = gantt?.shadowRoot?.querySelector('timeline-element');
    const container = gantt?.shadowRoot?.querySelector('#container');
    const headerRow = grid?.shadowRoot?.querySelector('#header tr');
    if (!grid?.$ || !timeline || !container || !headerRow) {
      return null;
    }
    return { grid, gantt, timeline, container, headerRow, table: grid.$.table, scroller: grid.$.scroller };
  }

  function themeVariable(name) {
    return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
  }

  /** Layout of the grid and the gantt, read in one go so that all values are from the same frame. */
  function snapshot() {
    const p = parts();
    if (!p) {
      return null;
    }
    const { grid, gantt, timeline, container, headerRow, table, scroller } = p;
    const tableBox = table.getBoundingClientRect();
    const scrollerBox = scroller.getBoundingClientRect();
    const containerBox = container.getBoundingClientRect();
    const headerBox = headerRow.getBoundingClientRect();
    const timelineBox = timeline.getBoundingClientRect();
    return {
      auraLoaded: themeVariable('--aura-background-color-light') !== '',
      lumoLoaded: themeVariable('--lumo-base-color') !== '',
      gantt: {
        scrollbarWidth: gantt.scrollbarWidth,
        alwaysShowHorizontalScrollbar: !!gantt.alwaysShowHorizontalScrollbar,
        timelineTop: timelineBox.top,
        timelineHeight: timelineBox.height,
        bottom: containerBox.bottom,
        rowsBottom: containerBox.top + container.clientTop + container.clientHeight,
        scrollTop: container.scrollTop,
        scrollRange: container.scrollHeight - container.clientHeight,
        overflowsX: container.scrollWidth > container.clientWidth,
      },
      grid: {
        headerTop: headerBox.top,
        headerHeight: headerBox.height,
        headerBorderBottomStyle: getComputedStyle(headerRow.querySelector('th')).borderBottomStyle,
        headerBeforeContent: getComputedStyle(headerRow, '::before').content,
        bottom: tableBox.bottom,
        right: tableBox.right,
        rowsBottom: Math.min(scrollerBox.bottom, tableBox.top + table.clientTop + table.clientHeight),
        contentRight: tableBox.left + table.clientLeft + table.clientWidth - parseFloat(getComputedStyle(table).paddingRight),
        visibleRight: scrollerBox.left + scroller.clientLeft + scroller.clientWidth,
        scrollTop: table.scrollTop,
        scrollRange: table.scrollHeight - table.clientHeight,
        overflowsX: table.scrollWidth > table.clientWidth,
      },
      // Rendered body rows. top is below the row's top border.
      rows: [...grid.shadowRoot.querySelectorAll('#items tr')]
        .filter(tr => !tr.hidden && tr.index !== undefined)
        .map(tr => {
          const box = tr.getBoundingClientRect();
          const cellStyle = getComputedStyle(tr.querySelector('td'));
          return {
            index: tr.index,
            caption: tr.querySelector('td slot')?.assignedElements()[0]?.textContent.trim() ?? '',
            top: box.top + parseFloat(cellStyle.borderTopWidth),
            bottom: box.bottom,
            height: box.height,
            borderTopStyle: cellStyle.borderTopStyle,
          };
        }),
      // Gantt rows in order. top is the top of the step's row, above its margin.
      steps: [...gantt.querySelectorAll(':scope > gantt-step-element')].map(step => ({
        caption: (step.caption ?? step.textContent).trim(),
        top: step.getBoundingClientRect().top - parseFloat(getComputedStyle(step).marginTop),
      })),
    };
  }

  // No pending server round trips.
  function isIdle() {
    const clients = window.Vaadin?.Flow?.clients;
    return !!clients && Object.values(clients).every(client => !client.isActive || !client.isActive());
  }

  let lastSignature = null;
  let stableFrames = 0;

  /** True when idle and the layout hasn't changed for a few animation frames. Poll with requestAnimationFrame. */
  function isStable() {
    const p = isIdle() ? parts() : null;
    // Inline styles too: the add-on sets them on the grid's table and scroller
    const current = p ? JSON.stringify([snapshot(), p.table.style.cssText, p.scroller.style.cssText]) : null;
    stableFrames = current !== null && current === lastSignature ? stableFrames + 1 : 0;
    lastSignature = current;
    return stableFrames >= 5;
  }

  function scrolledToBottom() {
    const p = parts();
    return !!p && p.container.scrollTop >= p.container.scrollHeight - p.container.clientHeight - 1;
  }

  return { snapshot, isStable, scrolledToBottom };
})();
