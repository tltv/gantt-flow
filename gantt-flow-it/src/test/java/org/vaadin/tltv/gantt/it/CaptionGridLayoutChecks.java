package org.vaadin.tltv.gantt.it;

import java.util.ArrayList;
import java.util.List;

import org.vaadin.tltv.gantt.it.LayoutSnapshot.GanttLayout;
import org.vaadin.tltv.gantt.it.LayoutSnapshot.GridLayout;
import org.vaadin.tltv.gantt.it.LayoutSnapshot.Row;
import org.vaadin.tltv.gantt.it.LayoutSnapshot.Step;

/**
 * Checks that the caption grid is in line with the gantt: header, rows, scroll
 * range and position, and scroll bars. Returns the problems found, empty when
 * all is fine.
 */
final class CaptionGridLayoutChecks {

	/** Width of an overlay scroll bar when expanded, same as gantt-element uses. */
	private static final double OVERLAY_SCROLLBAR_GUTTER = 16;

	enum Scrollbars {
		CLASSIC, OVERLAY
	}

	enum Theme {
		AURA, LUMO
	}

	/**
	 * Expected setup. Checked too, so that a test doesn't check a different setup
	 * than it means to.
	 */
	record Expected(Scrollbars scrollbars, Theme theme, boolean gridOverflowX) {
	}

	private final LayoutSnapshot layout;
	private final GanttLayout gantt;
	private final GridLayout grid;
	private final List<String> problems = new ArrayList<>();

	private CaptionGridLayoutChecks(LayoutSnapshot layout) {
		this.layout = layout;
		this.gantt = layout.gantt();
		this.grid = layout.grid();
	}

	static List<String> problems(LayoutSnapshot layout, Expected expected) {
		if (layout == null) {
			return List.of("grid or gantt is not rendered");
		}
		var checks = new CaptionGridLayoutChecks(layout);
		checks.checkSetup(expected);
		checks.checkHeader();
		checks.checkRows();
		checks.checkVerticalScrollbarHidden();
		checks.checkScrolling();
		checks.checkHorizontalScrollbars();
		return checks.problems;
	}

	private void checkSetup(Expected expected) {
		if (layout.auraLoaded() != (expected.theme() == Theme.AURA)
				|| layout.lumoLoaded() != (expected.theme() == Theme.LUMO)) {
			problem("expected only %s theme to be loaded, aura: %s, lumo: %s", expected.theme(),
					layout.auraLoaded(), layout.lumoLoaded());
		}
		if (isOverlay() != (expected.scrollbars() == Scrollbars.OVERLAY)) {
			problem("expected %s scroll bars, gantt.scrollbarWidth is %s", expected.scrollbars(),
					gantt.scrollbarWidth());
		}
		if (!gantt.overflowsX()) {
			problem("expected gantt to overflow horizontally");
		}
		if (grid.overflowsX() != expected.gridOverflowX()) {
			problem("expected grid column %sto overflow the grid", expected.gridOverflowX() ? "" : "not ");
		}
	}

	/** Header is as high as the timeline and draws the line between it and the first row. */
	private void checkHeader() {
		if (!near(grid.headerTop(), gantt.timelineTop()) || !near(grid.headerHeight(), gantt.timelineHeight())) {
			problem("header top/height %s/%s != timeline %s/%s", px(grid.headerTop()), px(grid.headerHeight()),
					px(gantt.timelineTop()), px(gantt.timelineHeight()));
		}
		if (!"solid".equals(grid.headerBorderBottomStyle())) {
			problem("header has no bottom border");
		}
		if (!"none".equals(grid.headerBeforeContent())) {
			problem("header row has an extra line (::before content %s)", grid.headerBeforeContent());
		}
	}

	/**
	 * Each visible row starts where its step's row starts. A row border is drawn
	 * on the last pixel of the previous row, like gantt draws its row lines.
	 */
	private void checkRows() {
		List<Row> visibleRows = layout.rows().stream()
				.filter(row -> row.height() > 0 && row.top() >= grid.headerBottom() - 0.5
						&& row.bottom() <= grid.rowsBottom() + 0.5)
				.toList();
		if (visibleRows.isEmpty()) {
			problem("no visible rows");
		}
		for (Row row : visibleRows) {
			if (row.index() >= layout.steps().size()) {
				problem("row %s '%s' has no step", row.index(), row.caption());
				continue;
			}
			Step step = layout.steps().get(row.index());
			if (!row.caption().equals(step.caption())) {
				problem("row %s caption '%s' != step caption '%s'", row.index(), row.caption(), step.caption());
			}
			if (!near(row.top(), step.top())) {
				problem("row %s '%s' is %spx off its step", row.index(), row.caption(), px(row.top() - step.top()));
			}
			if (row.index() == 0 && !"none".equals(row.borderTopStyle())) {
				problem("first row has a top border");
			}
		}
	}

	/** Grid's vertical scroll bar is outside of the visible area, content fills the visible width. */
	private void checkVerticalScrollbarHidden() {
		if (!near(grid.contentRight(), grid.visibleRight(), 1)) {
			problem("grid content ends at %s, visible area at %s", px(grid.contentRight()), px(grid.visibleRight()));
		}
		double hiddenWidth = grid.right() - grid.visibleRight();
		double scrollbarWidth = isOverlay() ? OVERLAY_SCROLLBAR_GUTTER : gantt.scrollbarWidth();
		if (hiddenWidth < scrollbarWidth - 0.5) {
			problem("grid's vertical scroll bar is visible: %spx of %spx hidden", px(hiddenWidth), px(scrollbarWidth));
		}
	}

	/** Rows end at the same height and scroll together. */
	private void checkScrolling() {
		if (!near(grid.rowsBottom(), gantt.rowsBottom(), 1)) {
			problem("rows end at %s in grid, at %s in gantt", px(grid.rowsBottom()), px(gantt.rowsBottom()));
		}
		if (!near(grid.scrollRange(), gantt.scrollRange(), 1)) {
			problem("scroll range %spx in grid, %spx in gantt", px(grid.scrollRange()), px(gantt.scrollRange()));
		}
		if (!near(grid.scrollTop(), gantt.scrollTop(), 1)) {
			problem("scrolled %spx in grid, %spx in gantt", px(grid.scrollTop()), px(gantt.scrollTop()));
		}
	}

	/** Both horizontal scroll bars are shown at the same height when the grid column overflows. */
	private void checkHorizontalScrollbars() {
		if (grid.overflowsX() != gantt.alwaysShowHorizontalScrollbar()) {
			problem("gantt.alwaysShowHorizontalScrollbar is %s, grid overflows: %s",
					gantt.alwaysShowHorizontalScrollbar(), grid.overflowsX());
		}
		if (grid.overflowsX() && !near(grid.bottom(), gantt.bottom(), 1)) {
			problem("horizontal scroll bars end at %s in grid, at %s in gantt", px(grid.bottom()), px(gantt.bottom()));
		}
	}

	private boolean isOverlay() {
		return !(gantt.scrollbarWidth() > 0);
	}

	private void problem(String format, Object... args) {
		problems.add(String.format(format, args));
	}

	private static boolean near(double a, double b) {
		return near(a, b, 0.5);
	}

	private static boolean near(double a, double b, double tolerance) {
		return Math.abs(a - b) <= tolerance;
	}

	/** Rounds to one decimal for messages. */
	private static String px(double value) {
		double rounded = Math.round(value * 10) / 10.0;
		return rounded == Math.rint(rounded) ? String.valueOf((long) rounded) : String.valueOf(rounded);
	}
}
