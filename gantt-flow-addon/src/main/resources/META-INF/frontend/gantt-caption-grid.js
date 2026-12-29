/*
 * Keeps the caption grid next to a gantt-element in line with it: header
 * height, vertical scroll position and range, and the horizontal scroll bars.
 * Works with classic and overlay scroll bars.
 */

// Width of an overlay scroll bar when expanded, same as gantt-element uses.
const OVERLAY_SCROLLBAR_GUTTER = 16;

const registrations = new WeakMap();

function layout(gantt, grid, registration) {
  const timeline = gantt.shadowRoot?.querySelector('timeline-element');
  if (!timeline) {
    return;
  }
  grid.style.setProperty('--gantt-caption-grid-header-height', timeline.clientHeight + 'px');
  const table = grid.$.table;
  const scroller = grid.$.scroller;
  const overlay = !(gantt.scrollbarWidth > 0);
  // Push table's vertical scroll bar outside of the scroller's visible area.
  // Overlay scroll bars don't take space, so the table gets padding for it instead.
  const hiddenWidth = overlay ? OVERLAY_SCROLLBAR_GUTTER : gantt.scrollbarWidth;
  table.style.width = `calc(100% + ${hiddenWidth}px)`;
  table.style.paddingRight = overlay ? `${hiddenWidth}px` : '';

  const gridOverflowX = table.scrollWidth > table.clientWidth;
  gantt.alwaysShowHorizontalScrollbar = gridOverflowX;
  // Height taken by gantt's horizontal scroll bar, or kept free for an overlay one.
  const horizontalScrollbarHeight = gantt.horizontalScrollbarHeight || 0;
  // With overlay scroll bars gantt content scrolls the gutter's height further, so the grid does too.
  table.style.paddingBottom = `${(overlay ? horizontalScrollbarHeight : 0) + 1}px`;
  if (!overlay && horizontalScrollbarHeight > 0 && !gridOverflowX) {
    // Classic scroll bar under the gantt only: end the grid above it.
    scroller.style.height = `calc(100% - ${horizontalScrollbarHeight}px)`;
    scroller.style.minHeight = scroller.style.height;
  } else {
    scroller.style.removeProperty('height');
    scroller.style.removeProperty('min-height');
  }

  // gantt-element syncs scroll positions only on scroll events. A new grid
  // starts from the top, so scroll it to gantt's position once it has rows.
  const container = gantt.shadowRoot.querySelector('#container');
  if (registration.syncScrollPosition && container
      && table.scrollHeight - table.clientHeight >= container.scrollTop - 1) {
    table.scrollTop = container.scrollTop;
    registration.syncScrollPosition = false;
  }
}

/**
 * Registers the grid's table as the gantt's scroll element. Layout is updated
 * when gantt's layout changes and when the grid is resized. Does nothing if the
 * grid is already registered. Returns a function that removes the registration.
 */
function register(gantt, grid) {
  const cleanup = () => unregister(gantt, grid);
  const current = registrations.get(gantt);
  if (current?.grid === grid) {
    return cleanup;
  }
  if (current) {
    unregister(gantt, current.grid);
  }
  grid.$.scroller.style.overflow = 'hidden';
  const table = grid.$.table;
  table.style.overflowY = 'scroll';
  // Keep table wider than scroller to hide its scroll bar (scroller is a row flexbox in base styles).
  table.style.flexShrink = '0';
  table.style.boxSizing = 'border-box';
  gantt.registerScrollElement(table);

  const registration = { grid, syncScrollPosition: true };
  registration.update = () => layout(gantt, grid, registration);
  registration.resizeObserver = new ResizeObserver(registration.update);
  registration.resizeObserver.observe(grid);
  gantt.addEventListener('gantt-element-layout-change', registration.update);
  registrations.set(gantt, registration);
  return cleanup;
}

/** Removes the registration done with register(), unless another grid has replaced it. */
function unregister(gantt, grid) {
  const registration = registrations.get(gantt);
  if (registration?.grid !== grid) {
    return;
  }
  registration.resizeObserver.disconnect();
  gantt.removeEventListener('gantt-element-layout-change', registration.update);
  registrations.delete(gantt);
  gantt.registerScrollElement(null);
  gantt.alwaysShowHorizontalScrollbar = false;
}

/** Updates the layout after gantt has rendered. */
async function refresh(gantt) {
  await gantt.updateComplete;
  await gantt.getTimeline();
  registrations.get(gantt)?.update();
}

window.Vaadin = window.Vaadin || {};
window.Vaadin.Flow = window.Vaadin.Flow || {};
window.Vaadin.Flow.tltvGanttCaptionGrid = { register, refresh };
