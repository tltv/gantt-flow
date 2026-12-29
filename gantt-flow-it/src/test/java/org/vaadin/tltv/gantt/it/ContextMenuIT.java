package org.vaadin.tltv.gantt.it;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Mouse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.MouseButton;

/**
 * Opens the context menu of the Gantt in Chromium, and checks that the server
 * gets the target under the pointer also when there is no click event: with a
 * long touch, and when the mouse moves while the button is down.
 */
class ContextMenuIT {

	private static final String BASE_URL = System.getProperty("it.baseUrl", "http://localhost:8888/");

	private static Playwright playwright;
	private static Browser browser;

	private final List<String> pageErrors = new ArrayList<>();
	private Page page;
	private GanttElement gantt;

	@BeforeAll
	static void launchBrowser() {
		playwright = Playwright.create();
		browser = playwright.chromium().launch();
	}

	@AfterAll
	static void closeBrowser() {
		if (playwright != null) {
			playwright.close();
		}
	}

	@BeforeEach
	void openPage() {
		page = browser.newPage(new Browser.NewPageOptions().setViewportSize(1300, 900).setHasTouch(true));
		page.onPageError(pageErrors::add);
		gantt = new GanttElement(page, page.locator("#gantt"));
		page.navigate(BASE_URL + "context-menu");
		gantt.waitUntilStable();
	}

	@AfterEach
	void closePage() {
		page.close();
		assertEquals(List.of(), pageErrors, "page errors");
	}

	@Test
	void secondaryClickOnStep() {
		secondaryClick(inStep("a1", 0.5), 0);
		assertMenu("1 a1 a1 2026-01-08");
	}

	@Test
	void secondaryClickOnBackgroundOfRow() {
		secondaryClick(inStep("b", 1.5), 0);
		assertMenu("2 b null 2026-01-15");
	}

	@Test
	void secondaryClickOnSubStep() {
		secondaryClick(inStep("b", 0.1), 0);
		assertMenu("2 b sub 2026-01-05");
	}

	@Test
	void mouseMovesWhileSecondaryButtonIsDown() {
		secondaryClick(inStep("a1", 0.5), 1);
		assertMenu("1 a1 a1 2026-01-08");
		page.keyboard().press("Escape");
		secondaryClick(inStep("b", 1.5), 1);
		assertMenu("2 b null 2026-01-15");
	}

	@Test
	void secondaryClickWhileMenuIsOpen() {
		secondaryClick(inStep("a1", 0.5), 0);
		assertMenu("1 a1 a1 2026-01-08");
		secondaryClick(inStep("b", 1.5), 0);
		assertMenu("2 b null 2026-01-15");
		secondaryClick(inStep("a1", 1.5), 0);
		assertMenu("1 a1 null 2026-01-15");
	}

	@Test
	void secondaryClickWhileMenuOfStepIsOpen() {
		secondaryClick(inStep("a", 0.5), 0);
		assertMenu("own menu 1");
		secondaryClick(inStep("a", 0.6), 0);
		assertMenu("own menu 2");
		secondaryClick(inStep("b", 1.5), 0);
		assertMenu("2 b null 2026-01-15");
		secondaryClick(inStep("a", 0.5), 0);
		assertMenu("own menu 3");
	}

	@Test
	void scrolledTimeline() {
		page.locator("#gantt").evaluate("gantt => gantt.shadowRoot.querySelector('#container').scrollLeft = 40");
		gantt.waitUntilStable();
		secondaryClick(inStep("b", 1.5), 0);
		assertMenu("2 b null 2026-01-15");
	}

	@Test
	void belowRows() {
		Point point = inStep("b", 1.5);
		secondaryClick(new Point(point.x(), point.y() + 60), 0);
		assertMenu("null null null 2026-01-15");
	}

	@Test
	void onTimeline() {
		BoundingBox box = page.locator("#gantt").boundingBox();
		secondaryClick(new Point(box.x + 100, box.y + 5), 0);
		assertMenu("null null null null");
	}

	@Test
	void longTouch() {
		longTouch(inStep("a1", 0.5));
		assertMenu("1 a1 a1 2026-01-08");
	}

	@Test
	void longTouchOnBackground() {
		longTouch(inStep("b", 1.5));
		assertMenu("2 b null 2026-01-15");
	}

	@Test
	void menuItemAddsChildForTarget() {
		longTouch(inStep("b", 1.5));
		item().click();
		assertThat(page.locator("#child")).hasText("b");
		gantt.waitUntilStable();
		assertEquals(List.of("a", "a1", "b", "new"), gantt.getStepUids());
	}

	private record Point(double x, double y) {
	}

	/** Point on the row of the step, as a fraction of the step's width from its start. */
	private Point inStep(String uid, double fraction) {
		BoundingBox box = gantt.getStep(uid).boundingBox();
		return new Point(Math.floor(box.x + box.width * fraction), Math.floor(box.y + box.height / 2));
	}

	private void secondaryClick(Point point, int moveBy) {
		page.mouse().move(point.x(), point.y());
		page.mouse().down(new Mouse.DownOptions().setButton(MouseButton.RIGHT));
		page.mouse().move(point.x() + moveBy, point.y());
		page.mouse().up(new Mouse.UpOptions().setButton(MouseButton.RIGHT));
	}

	/**
	 * Headless Chromium doesn't open context menus with touch, so this sends the
	 * events that browsers fire for a long touch.
	 */
	private void longTouch(Point point) {
		page.evaluate("""
				async ([x, y]) => {
					const target = document.elementFromPoint(x, y);
					const init = { bubbles: true, composed: true, cancelable: true };
					const touch = new Touch({ identifier: 1, target, clientX: x, clientY: y, pageX: x, pageY: y });
					target.dispatchEvent(new TouchEvent('touchstart', { ...init, touches: [touch], changedTouches: [touch] }));
					await new Promise(resolve => setTimeout(resolve, 600));
					target.dispatchEvent(new PointerEvent('contextmenu', { ...init, clientX: x, clientY: y, pointerType: 'touch' }));
					target.dispatchEvent(new TouchEvent('touchcancel', { ...init, touches: [], changedTouches: [touch] }));
				}""", List.of(point.x(), point.y()));
	}

	private void assertMenu(String target) {
		assertThat(item()).hasText(target);
	}

	private Locator item() {
		return page.locator("vaadin-context-menu-item");
	}
}
