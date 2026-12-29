package org.vaadin.tltv.gantt.it;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Path;
import java.util.List;

import org.vaadin.tltv.gantt.it.CaptionGridLayoutChecks.Expected;
import org.vaadin.tltv.gantt.it.CaptionGridLayoutChecks.Scrollbars;
import org.vaadin.tltv.gantt.it.CaptionGridLayoutChecks.Theme;

import com.microsoft.playwright.Mouse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;

/**
 * Page object for {@link CaptionGridView}. Actions are done like a user does
 * them (clicks, mouse wheel, dragging), and each one waits until the layout is
 * stable. Checks are in {@link CaptionGridLayoutChecks}.
 */
class CaptionGridPage {

	private static final String BASE_URL = System.getProperty("it.baseUrl", "http://localhost:8888/");
	private static final Path ARTIFACTS = Path.of(System.getProperty("it.artifacts", "target/it-artifacts"));
	/** How long to wait for the layout to be fixed after it looks stable. */
	private static final long CHECK_TIMEOUT_MILLIS = 3000;

	private final Page page;
	private final Scrollbars scrollbars;
	private final String testName;
	private Theme theme = Theme.AURA;

	CaptionGridPage(Page page, Scrollbars scrollbars, String testName) {
		this.page = page;
		this.scrollbars = scrollbars;
		this.testName = testName;
	}

	void open(String grid, String size) {
		page.navigate(BASE_URL + "caption-grid?grid=" + grid + "&size=" + size);
		waitForStableLayout();
	}

	void expandFirstRow() {
		int steps = stepCount();
		page.locator("#caption-grid vaadin-grid-tree-toggle").first().click();
		waitForStableLayout();
		assertEquals(steps + 2, stepCount(), "expanding the first row should add its two child steps to gantt");
	}

	void switchTheme() {
		theme = theme == Theme.AURA ? Theme.LUMO : Theme.AURA;
		page.locator("#switch-theme").click();
		waitForStableLayout();
	}

	void rebuildCaptionGrid() {
		page.locator("#rebuild-grid").click();
		waitForStableLayout();
	}

	/**
	 * Detaches the component and attaches it again in another request, so that it
	 * gets a new element in the browser.
	 *
	 * @param id "gantt" or "caption-grid"
	 */
	void reattach(String id) {
		page.locator("#toggle-" + id).click();
		assertThat(page.locator("#" + id)).hasCount(0);
		page.locator("#toggle-" + id).click();
		waitForStableLayout();
	}

	/** Clicks the button that sets the snap function: "js-function", "string" or "clear". */
	void setSnapFunction(String type) {
		page.locator("#snap-" + type).click();
		waitForStableLayout();
	}

	/**
	 * Calls the gantt's snap function with 10:08 as the start edge. The default
	 * snapping in the context returns 00:00. Null without a snap function.
	 */
	String snappedDate() {
		return (String) page.evaluate("""
				() => document.querySelector('#gantt').snapFunction?.(new Date('2026-01-05T10:08:00Z'),
					{ edge: 'start', snap: () => new Date('2026-01-05T00:00:00Z') }).toISOString() ?? null""");
	}

	/** Month and weekday names set to the gantt. */
	String localizedNames() {
		return (String) page.evaluate("""
				() => {
					const { monthNames, weekdayNames } = document.querySelector('#gantt');
					return JSON.stringify({ monthNames, weekdayNames });
				}""");
	}

	/** Scrolls the gantt with the mouse wheel to the bottom. Grid follows it. */
	void scrollToBottom() {
		BoundingBox gantt = page.locator("#gantt").boundingBox();
		page.mouse().move(gantt.x + gantt.width / 2, gantt.y + gantt.height / 2);
		for (int i = 0; i < 20 && !isScrolledToBottom(); i++) {
			page.mouse().wheel(0, 1000);
		}
		waitForStableLayout();
	}

	/** Drags the column's resize handle so that the column is wider than the grid. */
	void widenColumn() {
		BoundingBox handle = page.locator("#caption-grid [part~='resize-handle']").first().boundingBox();
		double x = handle.x + handle.width / 2;
		double y = handle.y + handle.height / 2;
		page.mouse().move(x, y);
		page.mouse().down();
		page.mouse().move(x + 600, y, new Mouse.MoveOptions().setSteps(10));
		page.mouse().up();
		waitForStableLayout();
	}

	/**
	 * Asserts that the caption grid is in line with the gantt. Retries for a short
	 * while, as the layout can still be updated after it looks stable.
	 */
	void assertInLine(String state, boolean gridOverflowX) {
		var expected = new Expected(scrollbars, theme, gridOverflowX);
		long deadline = System.currentTimeMillis() + CHECK_TIMEOUT_MILLIS;
		List<String> problems = CaptionGridLayoutChecks.problems(snapshot(), expected);
		while (!problems.isEmpty() && System.currentTimeMillis() < deadline) {
			page.waitForTimeout(100);
			problems = CaptionGridLayoutChecks.problems(snapshot(), expected);
		}
		if (!problems.isEmpty()) {
			Path screenshot = ARTIFACTS.resolve(testName + " - " + state + ".png");
			page.screenshot(new Page.ScreenshotOptions().setPath(screenshot));
			fail(state + ": caption grid is not in line with gantt (screenshot " + screenshot + "):\n  - "
					+ String.join("\n  - ", problems));
		}
	}

	private LayoutSnapshot snapshot() {
		return LayoutSnapshot.from(page.evaluate("() => window.__layoutSnapshot.snapshot()"));
	}

	private void waitForStableLayout() {
		page.waitForFunction("() => window.__layoutSnapshot.isStable()");
	}

	private boolean isScrolledToBottom() {
		return (Boolean) page.evaluate("() => window.__layoutSnapshot.scrolledToBottom()");
	}

	private int stepCount() {
		return page.locator("#gantt > gantt-step-element").count();
	}
}
