package org.vaadin.tltv.gantt.it;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.ElementHandle;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

/**
 * Drags steps with their branches to other rows in Chromium, and checks that
 * the browser has the same order as the server and that step elements are moved,
 * not recreated.
 */
class StepMoveIT {

	private static final String BASE_URL = System.getProperty("it.baseUrl", "http://localhost:8888/");

	private static Playwright playwright;
	private static Browser browser;

	private final List<String> pageErrors = new ArrayList<>();
	private Page page;
	private GanttElement gantt;
	private List<ElementHandle> originalSteps;
	private int moves;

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
		page = browser.newPage(new Browser.NewPageOptions().setViewportSize(1300, 900));
		page.onPageError(pageErrors::add);
		gantt = new GanttElement(page, page.locator("#gantt"));
	}

	@AfterEach
	void closePage() {
		page.close();
	}

	@ParameterizedTest(name = "caption grid: {0}")
	@ValueSource(strings = { "none", "tree" })
	void branchMovesWithDraggedStep(String grid) {
		page.navigate(BASE_URL + "step-move?grid=" + grid);
		gantt.waitUntilStable();
		assertOrder("a", "a1", "a1x", "a2", "b", "c", "c1", "c2", "d");
		originalSteps = gantt.getSteps();

		dragStep("a", "b");
		assertMoved("b", "c", "c1", "c2", "a", "a1", "a1x", "a2", "d");

		dragStep("a", "d");
		assertMoved("b", "c", "c1", "c2", "d", "a", "a1", "a1x", "a2");

		dragStep("c", "a");
		assertMoved("b", "d", "a", "a1", "a1x", "c", "c1", "c2", "a2");

		dragStep("c", "b");
		assertMoved("c", "c1", "c2", "b", "d", "a", "a1", "a1x", "a2");

		dragStep("a1", "d");
		assertMoved("c", "c1", "c2", "b", "a1", "a1x", "d", "a", "a2");

		dragStep("b", "a");
		assertMoved("c", "c1", "c2", "b", "d", "a", "a2", "a1", "a1x");

		assertEquals(List.of(), pageErrors, "page errors");
	}

	@ParameterizedTest(name = "caption grid: {0}")
	@ValueSource(strings = { "none", "tree" })
	void branchWithOneChildMovesDown(String grid) {
		page.navigate(BASE_URL + "step-move?grid=" + grid);
		gantt.waitUntilStable();
		originalSteps = gantt.getSteps();

		dragStep("a1", "a1x"); // the last row of the branch is over a2
		assertMoved("a", "a2", "a1", "a1x", "b", "c", "c1", "c2", "d");

		assertEquals(List.of(), pageErrors, "page errors");
	}

	private void dragStep(String uid, String targetUid) {
		gantt.dragStep(uid, targetUid);
		moves++;
	}

	private void assertMoved(String... expected) {
		assertOrder(expected);
		assertTrue(originalSteps.stream().allMatch(step -> (Boolean) step.evaluate("step => step.isConnected")),
				"step elements should be moved, not recreated");
		assertEquals(List.of("sub"), gantt.getSubStepUids("a1"), "sub steps of a1");
	}

	/** Asserts the order of the steps in the server and in the browser. */
	private void assertOrder(String... expected) {
		assertThat(page.locator("#order")).hasText(moves + ":" + String.join(",", expected));
		assertEquals(List.of(expected), gantt.getStepUids(), "order in the browser");
	}
}
