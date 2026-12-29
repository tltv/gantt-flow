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
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

/**
 * Uses the Gantt with the keyboard in Chromium, and checks the events and key
 * settings of the server.
 */
class KeyboardNavigationIT {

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
		page = browser.newPage();
		page.onPageError(pageErrors::add);
		gantt = new GanttElement(page, page.locator("#gantt"));
		page.navigate(BASE_URL + "keyboard-navigation");
		gantt.waitUntilStable();
	}

	@AfterEach
	void closePage() {
		page.close();
		assertEquals(List.of(), pageErrors, "page errors");
	}

	@Test
	void clickRow() {
		press("Enter", "ArrowDown", "Space");
		assertEvent("background b null");
	}

	@Test
	void moveInTime() {
		press("Enter", "Enter", "Enter", "ArrowRight", "Enter");
		assertEvent("move a 2026-01-06 [a, b]");
	}

	@Test
	void moveToNextRow() {
		press("Enter", "Enter", "Enter", "ArrowDown", "Enter");
		assertEvent("move a 2026-01-05 [b, a]");
		gantt.waitUntilStable();
		assertEquals(List.of("b", "a"), gantt.getStepUids());
	}

	@Test
	void resize() {
		press("Enter", "Enter", "Enter", "Control+ArrowRight", "Enter");
		assertEvent("resize a 2026-01-13");
	}

	@Test
	void changedAndResetKeys() {
		press("Enter", "Space", "Enter", "Space");
		// Space clicked the row but not the step
		assertEvent("background a null");
		page.keyboard().press("F2");
		assertEvent("click a");

		page.locator("#reset").click();
		gantt.waitUntilStable();
		press("Enter", "Space");
		assertEvent("background a null");
		press("Enter", "Enter", "F2");
		gantt.waitUntilStable();
		assertEvent("background a null");
		page.keyboard().press("Space");
		assertEvent("click a");
	}

	@Test
	void disabled() {
		page.locator("#disable").click();
		assertThat(container()).not().hasAttribute("tabindex", "0");
	}

	/** Focuses the content of the Gantt and presses the keys. */
	private void press(String... keys) {
		container().focus();
		for (String key : keys) {
			page.keyboard().press(key);
		}
	}

	private Locator container() {
		return page.locator("#gantt #container");
	}

	private void assertEvent(String event) {
		assertThat(page.locator("#event")).hasText(event);
	}
}
