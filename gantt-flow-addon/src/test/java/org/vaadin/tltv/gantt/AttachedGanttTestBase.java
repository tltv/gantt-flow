package org.vaadin.tltv.gantt;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.vaadin.tltv.gantt.element.StepElement;
import org.vaadin.tltv.gantt.model.GanttStep;

import com.vaadin.browserless.BrowserlessUIContext;

/**
 * Base class for tests that need {@link Gantt} attached to a UI. Step elements
 * are created by signal effects, which only run for attached components.
 */
abstract class AttachedGanttTestBase {

    protected Gantt gantt;
    protected BrowserlessUIContext window;

    @BeforeEach
    void attachGantt() {
        gantt = new Gantt();
        window = BrowserlessUIContext.forComponent(gantt);
    }

    @AfterEach
    void closeWindow() {
        window.close();
    }

    protected static List<String> uids(Stream<StepElement> elements) {
        return elements.map(StepElement::getUid).toList();
    }

    protected static List<String> stepUids(Stream<? extends GanttStep> steps) {
        return steps.map(GanttStep::getUid).toList();
    }

    /** Uids of the step elements that are DOM children of the given step's element. */
    protected List<String> childElementUids(String stepUid) {
        return uids(gantt.getStepElement(stepUid).getChildren()
                .filter(StepElement.class::isInstance).map(StepElement.class::cast));
    }
}
