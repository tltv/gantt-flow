package org.vaadin.tltv.gantt.it;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.vaadin.tltv.gantt.it.CaptionGridLayoutChecks.Scrollbars;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

/**
 * Checks in Chromium that the caption grid stays in line with the gantt: header
 * height, rows, scroll range and position, and the scroll bars. Runs with
 * classic and overlay scroll bars, as they are handled differently. Each test
 * goes through several states on one page to keep the number of page loads low:
 * both themes, scrolled to bottom and a column wider than the grid.
 */
class CaptionGridIT {

	private static final String LAYOUT_SNAPSHOT_SCRIPT = readResource("/layout-snapshot.js");

	private static Playwright playwright;
	private static Browser classicScrollbars;
	private static Browser overlayScrollbars;

	@BeforeAll
	static void launchBrowsers() {
		playwright = Playwright.create();
		classicScrollbars = launch(false);
		overlayScrollbars = launch(true);
	}

	@AfterAll
	static void closeBrowsers() {
		if (playwright != null) {
			playwright.close();
		}
	}

	/**
	 * Headless Chromium hides scroll bars by default (--hide-scrollbars). Hidden
	 * scroll bars don't take space, so for the layout they are the same as overlay
	 * scroll bars on every OS (Chromium's OverlayScrollbar feature has no effect on
	 * Linux). Classic scroll bars need the option left out.
	 */
	private static Browser launch(boolean overlay) {
		var options = new BrowserType.LaunchOptions();
		if (!overlay) {
			options.setIgnoreDefaultArgs(List.of("--hide-scrollbars"));
		}
		return playwright.chromium().launch(options);
	}

	static Stream<Arguments> setups() {
		List<Arguments> setups = new ArrayList<>();
		for (Scrollbars scrollbars : Scrollbars.values()) {
			for (String grid : List.of("grid", "tree")) {
				for (String size : List.of("auto", "full")) {
					setups.add(Arguments.of(scrollbars, grid, size));
				}
			}
		}
		return setups.stream();
	}

	@ParameterizedTest(name = "{0} scroll bars, {1}, {2} height")
	@MethodSource("setups")
	void captionGridStaysInLineWithGantt(Scrollbars scrollbars, String grid, String size, TestInfo testInfo) {
		Browser browser = scrollbars == Scrollbars.OVERLAY ? overlayScrollbars : classicScrollbars;
		try (BrowserContext context = browser
				.newContext(new Browser.NewContextOptions().setViewportSize(1200, 600))) {
			context.addInitScript(LAYOUT_SNAPSHOT_SCRIPT);
			Page page = context.newPage();
			var view = new CaptionGridPage(page, scrollbars, testInfo.getDisplayName().replaceAll("[^\\w.-]+", "_"));
			boolean fullSize = "full".equals(size);

			view.open(grid, size);
			if ("tree".equals(grid)) {
				view.expandFirstRow();
			}
			view.assertInLine("Aura", false);
			if (fullSize) {
				view.scrollToBottom();
				view.assertInLine("Aura, scrolled to bottom", false);
			}

			view.switchTheme();
			view.assertInLine("Lumo", false);

			view.widenColumn();
			view.assertInLine("Lumo, wide column", true);

			view.switchTheme();
			view.assertInLine("Aura, wide column", true);
			if (fullSize) {
				view.scrollToBottom();
				view.assertInLine("Aura, wide column, scrolled to bottom", true);
			}

			if ("grid".equals(grid)) {
				view.rebuildCaptionGrid();
				view.assertInLine("Aura, rebuilt grid", false);
			}
		}
	}

	@ParameterizedTest(name = "{0} scroll bars, {1} reattached")
	@CsvSource({ "CLASSIC, gantt", "CLASSIC, caption-grid", "OVERLAY, gantt", "OVERLAY, caption-grid" })
	void captionGridStaysInLineAfterReattach(Scrollbars scrollbars, String reattached, TestInfo testInfo) {
		Browser browser = scrollbars == Scrollbars.OVERLAY ? overlayScrollbars : classicScrollbars;
		try (BrowserContext context = browser
				.newContext(new Browser.NewContextOptions().setViewportSize(1200, 600))) {
			context.addInitScript(LAYOUT_SNAPSHOT_SCRIPT);
			Page page = context.newPage();
			List<String> pageErrors = new ArrayList<>();
			page.onPageError(pageErrors::add);
			var view = new CaptionGridPage(page, scrollbars, testInfo.getDisplayName().replaceAll("[^\\w.-]+", "_"));

			view.open("grid", "full");
			view.scrollToBottom();
			view.assertInLine("before reattach", false);

			view.reattach(reattached);
			view.assertInLine("reattached", false);
			view.scrollToBottom();
			view.assertInLine("reattached, scrolled to bottom", false);

			view.rebuildCaptionGrid();
			view.scrollToBottom();
			view.assertInLine("reattached, rebuilt grid", false);
			assertEquals(List.of(), pageErrors);
		}
	}

	@Test
	void localizedNamesAreKeptAfterReattach() {
		try (BrowserContext context = overlayScrollbars.newContext()) {
			context.addInitScript(LAYOUT_SNAPSHOT_SCRIPT);
			var view = new CaptionGridPage(context.newPage(), Scrollbars.OVERLAY, "localized names");
			view.open("grid", "auto");
			String names = view.localizedNames();
			assertTrue(names.contains("January") && names.contains("Sunday"), names);

			view.reattach("gantt");
			assertEquals(names, view.localizedNames());
		}
	}

	@Test
	void snapFunctionIsSetAndKeptAfterReattach() {
		try (BrowserContext context = overlayScrollbars.newContext()) {
			context.addInitScript(LAYOUT_SNAPSHOT_SCRIPT);
			var view = new CaptionGridPage(context.newPage(), Scrollbars.OVERLAY, "snap function");
			view.open("grid", "auto");
			assertNull(view.snappedDate());

			view.setSnapFunction("js-function");
			assertEquals("2026-01-05T10:15:00.000Z", view.snappedDate());
			view.reattach("gantt");
			assertEquals("2026-01-05T10:15:00.000Z", view.snappedDate());

			view.setSnapFunction("string");
			assertEquals("2026-01-05T00:00:00.000Z", view.snappedDate());

			view.setSnapFunction("js-function");
			view.setSnapFunction("clear");
			assertNull(view.snappedDate());
		}
	}

	private static String readResource(String name) {
		try (InputStream in = CaptionGridIT.class.getResourceAsStream(name)) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new IllegalStateException("Can't read " + name, e);
		}
	}
}
