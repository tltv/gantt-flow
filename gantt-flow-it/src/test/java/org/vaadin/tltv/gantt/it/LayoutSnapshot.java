package org.vaadin.tltv.gantt.it;

import java.util.List;
import java.util.Map;

/**
 * Layout of the caption grid and the gantt next to it, read in the browser in
 * one go by {@code snapshot()} in layout-snapshot.js. Positions are in CSS
 * pixels relative to the viewport.
 */
record LayoutSnapshot(boolean auraLoaded, boolean lumoLoaded, GanttLayout gantt, GridLayout grid, List<Row> rows,
		List<Step> steps) {

	/**
	 * @param rowsBottom bottom of the area where rows are visible, above a
	 *                   classic horizontal scroll bar
	 */
	record GanttLayout(double scrollbarWidth, boolean alwaysShowHorizontalScrollbar, double timelineTop,
			double timelineHeight, double bottom, double rowsBottom, double scrollTop, double scrollRange,
			boolean overflowsX) {
	}

	/**
	 * @param rowsBottom   bottom of the area where rows are visible
	 * @param contentRight right edge of the table's content, without its vertical
	 *                     scroll bar or the padding for an overlay one
	 * @param visibleRight right edge of the grid's visible area
	 */
	record GridLayout(double headerTop, double headerHeight, String headerBorderBottomStyle,
			String headerBeforeContent, double bottom, double right, double rowsBottom, double contentRight,
			double visibleRight, double scrollTop, double scrollRange, boolean overflowsX) {

		double headerBottom() {
			return headerTop + headerHeight;
		}
	}

	/** Rendered grid body row. {@code top} is below the row's top border. */
	record Row(int index, String caption, double top, double bottom, double height, String borderTopStyle) {
	}

	/** Gantt row. {@code top} is the top of the step's row, above its margin. */
	record Step(String caption, double top) {
	}

	/** Parses the result of {@code snapshot()}, or returns null if the page isn't rendered yet. */
	@SuppressWarnings("unchecked")
	static LayoutSnapshot from(Object result) {
		if (!(result instanceof Map<?, ?> map)) {
			return null;
		}
		var values = new Values((Map<String, Object>) map);
		var gantt = values.values("gantt");
		var grid = values.values("grid");
		return new LayoutSnapshot(values.bool("auraLoaded"), values.bool("lumoLoaded"),
				new GanttLayout(gantt.number("scrollbarWidth"), gantt.bool("alwaysShowHorizontalScrollbar"),
						gantt.number("timelineTop"), gantt.number("timelineHeight"), gantt.number("bottom"),
						gantt.number("rowsBottom"), gantt.number("scrollTop"), gantt.number("scrollRange"),
						gantt.bool("overflowsX")),
				new GridLayout(grid.number("headerTop"), grid.number("headerHeight"),
						grid.string("headerBorderBottomStyle"), grid.string("headerBeforeContent"),
						grid.number("bottom"), grid.number("right"), grid.number("rowsBottom"),
						grid.number("contentRight"), grid.number("visibleRight"), grid.number("scrollTop"),
						grid.number("scrollRange"), grid.bool("overflowsX")),
				values.list("rows").stream()
						.map(row -> new Row((int) row.number("index"), row.string("caption"), row.number("top"),
								row.number("bottom"), row.number("height"), row.string("borderTopStyle")))
						.toList(),
				values.list("steps").stream().map(step -> new Step(step.string("caption"), step.number("top")))
						.toList());
	}

	/** Typed access to a JSON object from Playwright: numbers are Integer or Double. */
	private record Values(Map<String, Object> map) {

		double number(String key) {
			return ((Number) map.get(key)).doubleValue();
		}

		boolean bool(String key) {
			return Boolean.TRUE.equals(map.get(key));
		}

		String string(String key) {
			return String.valueOf(map.get(key));
		}

		@SuppressWarnings("unchecked")
		Values values(String key) {
			return new Values((Map<String, Object>) map.get(key));
		}

		@SuppressWarnings("unchecked")
		List<Values> list(String key) {
			return ((List<Map<String, Object>>) map.get(key)).stream().map(Values::new).toList();
		}
	}
}
