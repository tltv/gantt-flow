package org.vaadin.tltv.gantt.it;

import java.util.List;
import java.util.NoSuchElementException;

import com.microsoft.playwright.ElementHandle;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Mouse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;

/**
 * The Gantt component in the browser. Reads its steps from the DOM, and does
 * actions with the mouse like a user does them.
 */
public class GanttElement {

	private static final String STEP_TAG = "gantt-step-element";
	/** True when Flow is idle and the steps have stayed in place for a while. */
	private static final String IS_STABLE = """
			gantt => {
				const idle = Object.values(window.Vaadin?.Flow?.clients ?? {}).every(c => !c.isActive?.());
				const steps = [...gantt.querySelectorAll(':scope > gantt-step-element')];
				const now = JSON.stringify(steps.map(e => [e.uid, e.getBoundingClientRect()]));
				if (!idle || now !== gantt.__steps) {
					gantt.__steps = now;
					gantt.__stableSince = performance.now();
				}
				return performance.now() - gantt.__stableSince > 200;
			}""";

	private final Page page;
	private final Locator root;

	/**
	 * @param page page with the component
	 * @param root locator of the component's root element
	 */
	public GanttElement(Page page, Locator root) {
		this.page = page;
		this.root = root;
	}

	/** Uids of the steps in row order, without sub steps. */
	public List<String> getStepUids() {
		return uids(steps());
	}

	/** Uids of the sub steps inside the step. */
	public List<String> getSubStepUids(String stepUid) {
		return getStep(stepUid).querySelectorAll(STEP_TAG).stream().map(GanttElement::uid).toList();
	}

	/** Current step elements in row order, without sub steps. */
	public List<ElementHandle> getSteps() {
		return steps().elementHandles();
	}

	/** Current element of the step. */
	public ElementHandle getStep(String uid) {
		return getSteps().stream().filter(step -> uid.equals(uid(step))).findFirst()
				.orElseThrow(() -> new NoSuchElementException("No step with uid " + uid));
	}

	/**
	 * Drags the step to the row of the target step, and waits until the steps are
	 * stable.
	 */
	public void dragStep(String uid, String targetUid) {
		BoundingBox from = getStep(uid).boundingBox();
		BoundingBox to = getStep(targetUid).boundingBox();
		// right side of the step, to not hit a sub step in the beginning of it
		double x = from.x + from.width * 0.7;
		page.mouse().move(x, from.y + from.height / 2);
		page.mouse().down();
		// rows are reordered live, so go through the rows between
		page.mouse().move(x + 3, to.y + to.height / 2, new Mouse.MoveOptions().setSteps(16));
		waitUntilStable();
		page.mouse().up();
		waitUntilStable();
	}

	/** Waits until the server has responded and the steps stay in place. */
	public void waitUntilStable() {
		page.waitForFunction(IS_STABLE, root.elementHandle());
	}

	private Locator steps() {
		return root.locator("> " + STEP_TAG);
	}

	@SuppressWarnings("unchecked")
	private static List<String> uids(Locator steps) {
		return (List<String>) steps.evaluateAll("steps => steps.map(step => step.uid)");
	}

	private static String uid(ElementHandle step) {
		return (String) step.evaluate("step => step.uid");
	}
}
