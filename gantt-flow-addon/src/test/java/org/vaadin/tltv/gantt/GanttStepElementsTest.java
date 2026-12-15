package org.vaadin.tltv.gantt;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.vaadin.tltv.gantt.TestSteps.step;
import static org.vaadin.tltv.gantt.TestSteps.subStep;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.vaadin.tltv.gantt.element.StepElement;
import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.model.Step;
import org.vaadin.tltv.gantt.model.SubStep;

/**
 * Tests for the {@link StepElement} tree that {@link Gantt} keeps in sync with
 * its steps.
 */
class GanttStepElementsTest extends AttachedGanttTestBase {

    private static final LocalDateTime T9 = LocalDateTime.of(2026, 1, 1, 9, 0);
    private static final LocalDateTime T10 = LocalDateTime.of(2026, 1, 1, 10, 0);
    private static final LocalDateTime T11 = LocalDateTime.of(2026, 1, 1, 11, 0);

    @Test
    void stepElementIsCreatedForEachStep() {
        gantt.addSteps(step("a"), step("b"), step("c"));

        assertEquals(List.of("a", "b", "c"), uids(gantt.getStepElements()));
        assertEquals(List.of("a", "b", "c"), uids(gantt.getChildren()
                .filter(StepElement.class::isInstance).map(StepElement.class::cast)));
    }

    @Test
    void stepElementReflectsModel() {
        Step step = step("a", LocalDateTime.of(2026, 1, 1, 8, 30), LocalDateTime.of(2026, 1, 2, 16, 45));
        step.setCaption("Caption");
        step.setBackgroundColor("red");
        gantt.addStep(step);

        StepElement element = gantt.getStepElement("a");

        assertSame(step, element.getModel());
        assertEquals("a", element.getUid());
        assertEquals("a", element.getElement().getProperty("uid"));
        assertEquals("Caption", element.getCaption());
        assertEquals("red", element.getBackgroundColor());
        assertEquals("2026-01-01T08:30:00", element.getElement().getAttribute("start"));
        assertEquals("2026-01-02T16:45:00", element.getElement().getAttribute("end"));
        assertEquals(LocalDateTime.of(2026, 1, 1, 8, 30), element.getStartDateTime());
        assertEquals(LocalDateTime.of(2026, 1, 2, 16, 45), element.getEndDateTime());
    }

    @Test
    void subStepElementsAreChildrenOfOwnerElement() {
        Step a = step("a");
        Step b = step("b");
        gantt.addSteps(a, b);
        gantt.addSubStep(subStep(a, "a1", T9, T10));
        gantt.addSubStep(subStep(a, "a2", T10, T11));
        gantt.addSubStep(subStep(b, "b1", T9, T10));

        assertEquals(List.of("a1", "a2"), childElementUids("a"));
        assertEquals(List.of("b1"), childElementUids("b"));
        assertEquals(List.of("a", "b"), uids(gantt.getStepElements()));
        assertEquals(List.of("a", "a1", "a2", "b", "b1"), uids(gantt.getFlatStepElements()));
        assertEquals(List.of("a1", "a2", "b1"), uids(gantt.getSubStepElements()));
        assertEquals(List.of("a1", "a2"), uids(gantt.getSubStepElements("a")));
        assertEquals(List.of("b1"), uids(gantt.getSubStepElements("b")));
    }

    @Test
    void subStepElementReflectsModel() {
        Step a = step("a");
        gantt.addStep(a);
        SubStep sub = subStep(a, "a1", T9, T10);
        sub.setBackgroundColor("green");
        gantt.addSubStep(sub);

        StepElement element = gantt.getStepElement("a1");

        assertSame(sub, element.getModel());
        assertEquals("a1", element.getCaption());
        assertEquals("green", element.getBackgroundColor());
        assertEquals(T9, element.getStartDateTime());
        assertEquals(T10, element.getEndDateTime());
    }

    @Test
    void getSubStepElementsForUnknownStepIsEmpty() {
        gantt.addStep(step("a"));

        assertEquals(List.of(), uids(gantt.getSubStepElements("unknown")));
        assertEquals(List.of(), uids(gantt.getSubStepElements("a")));
    }

    @Test
    void getStepElementReturnsInstanceInTheDom() {
        Step a = step("a");
        gantt.addStep(a);
        gantt.addSubStep(subStep(a, "a1", T9, T10));

        assertSame(gantt.getStepElements().findFirst().orElseThrow(), gantt.getStepElement("a"));
        assertSame(gantt.getSubStepElements().findFirst().orElseThrow(), gantt.getStepElement("a1"));
        assertSame(gantt.getStepElement("a"), gantt.getStepElementOptional("a").orElseThrow());
    }

    @Test
    void unknownStepElement() {
        gantt.addStep(step("a"));

        assertNull(gantt.getStepElement("unknown"));
        assertTrue(gantt.getStepElementOptional("unknown").isEmpty());
    }

    @Test
    void stepElementRequestedBeforeAttachIsUsedAfterAttach() {
        Gantt detached = new Gantt();
        detached.addStep(step("a"));
        StepElement early = detached.getStepElement("a");

        gantt.getUI().orElseThrow().add(detached);

        assertSame(early, detached.getStepElements().findFirst().orElseThrow());
        assertSame(early, detached.getStepElement("a"));
    }

    @Test
    void containsGanttStepUsesElements() {
        Step a = step("a");
        gantt.addStep(a);
        gantt.addSubStep(subStep(a, "a1", T9, T10));

        assertTrue(gantt.contains((GanttStep) step("a")));
        assertTrue(gantt.contains((GanttStep) subStep(a, "a1", T9, T10)));
        assertFalse(gantt.contains((GanttStep) step("unknown")));
    }

    @Test
    void refreshUpdatesElementFromModel() {
        Step a = step("a");
        gantt.addStep(a);
        a.setCaption("New caption");
        a.setBackgroundColor("blue");
        a.setStartDate(T9);
        a.setEndDate(T11);

        gantt.refresh("a");

        StepElement element = gantt.getStepElement("a");
        assertEquals("New caption", element.getCaption());
        assertEquals("blue", element.getBackgroundColor());
        assertEquals(T9, element.getStartDateTime());
        assertEquals(T11, element.getEndDateTime());
    }

    @Test
    void refreshSubStep() {
        Step a = step("a");
        gantt.addStep(a);
        SubStep sub = subStep(a, "a1", T9, T10);
        gantt.addSubStep(sub);
        sub.setCaption("New caption");

        gantt.refresh("a1");

        assertEquals("New caption", gantt.getStepElement("a1").getCaption());
    }

    @Test
    void refreshUnknownStepDoesNothing() {
        gantt.addStep(step("a"));
        assertDoesNotThrow(() -> gantt.refresh("unknown"));
    }

    @Test
    void stepElementsFollowRemovalAndInsertion() {
        Step a = step("a");
        Step b = step("b");
        Step c = step("c");
        gantt.addSteps(a, b, c);

        gantt.removeStep(b);
        assertEquals(List.of("a", "c"), uids(gantt.getStepElements()));

        gantt.addStep(1, b);
        assertEquals(List.of("a", "b", "c"), uids(gantt.getStepElements()));
    }
}
