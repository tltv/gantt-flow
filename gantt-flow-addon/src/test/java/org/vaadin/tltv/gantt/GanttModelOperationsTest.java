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
import java.util.stream.Stream;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.model.Step;
import org.vaadin.tltv.gantt.model.SubStep;

/**
 * Tests for adding, moving and removing steps and sub steps in an attached
 * {@link Gantt}. Each test checks both the model and the element tree.
 */
class GanttModelOperationsTest extends AttachedGanttTestBase {

    private static final LocalDateTime T8 = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final LocalDateTime T9 = LocalDateTime.of(2026, 1, 1, 9, 0);
    private static final LocalDateTime T10 = LocalDateTime.of(2026, 1, 1, 10, 0);
    private static final LocalDateTime T11 = LocalDateTime.of(2026, 1, 1, 11, 0);
    private static final LocalDateTime T17 = LocalDateTime.of(2026, 1, 1, 17, 0);

    private Step a;
    private Step b;
    private Step c;

    private void addThreeSteps() {
        a = step("a");
        b = step("b");
        c = step("c");
        gantt.addSteps(a, b, c);
    }

    private void assertOrder(String... expected) {
        assertEquals(List.of(expected), stepUids(gantt.getSteps()), "model order");
        assertEquals(List.of(expected), uids(gantt.getStepElements()), "element order");
    }

    // add

    @Test
    void addStepAtIndex() {
        addThreeSteps();

        gantt.addStep(1, step("new"));

        assertOrder("a", "new", "b", "c");
    }

    @Test
    void addStepAtFirstAndLastIndex() {
        addThreeSteps();

        gantt.addStep(0, step("first"));
        gantt.addStep(4, step("last"));

        assertOrder("first", "a", "b", "c", "last");
    }

    @Test
    void addExistingStepAtIndexMovesIt() {
        addThreeSteps();

        gantt.addStep(2, a);

        assertOrder("b", "c", "a");
    }

    // move steps

    @Test
    void moveStepForward() {
        addThreeSteps();

        gantt.moveStep(2, a);

        assertOrder("b", "c", "a");
    }

    @Test
    void moveStepBackward() {
        addThreeSteps();

        gantt.moveStep(0, c);

        assertOrder("c", "a", "b");
    }

    @Test
    void moveStepToSameIndexKeepsOrder() {
        addThreeSteps();

        gantt.moveStep(1, b);

        assertOrder("a", "b", "c");
    }

    @Test
    void moveUnknownStepDoesNothing() {
        addThreeSteps();

        gantt.moveStep(0, step("unknown"));

        assertOrder("a", "b", "c");
    }

    @Test
    void moveStepKeepsSubStepElements() {
        addThreeSteps();
        gantt.addSubStep(subStep(a, "a1", T9, T10));

        gantt.moveStep(2, a);

        assertOrder("b", "c", "a");
        assertEquals(List.of("a1"), childElementUids("a"));
    }

    @Test
    void moveStepWithGanttStepTypeMovesStep() {
        addThreeSteps();

        gantt.moveStep(2, (GanttStep) a);

        assertOrder("b", "c", "a");
    }

    // move sub steps

    @Test
    void moveSubStepToAnotherOwner() {
        addThreeSteps();
        SubStep sub = subStep(a, "a1", T9, T10);
        gantt.addSubStep(sub);

        gantt.moveSubStep(2, sub);

        assertSame(c, sub.getOwner());
        assertEquals(List.of(), childElementUids("a"));
        assertEquals(List.of("a1"), childElementUids("c"));
        assertSame(sub, gantt.getSubStep("a1"));
        assertEquals(2, gantt.indexOf("a1"));
    }

    @Test
    void moveSubStepToAnotherOwnerAppendsAfterExistingSubSteps() {
        addThreeSteps();
        SubStep sub = subStep(a, "a1", T9, T10);
        gantt.addSubStep(sub);
        gantt.addSubStep(subStep(b, "b1", T10, T11));

        gantt.moveSubStep(1, sub);

        assertEquals(List.of("b1", "a1"), childElementUids("b"));
    }

    @Test
    void extendOwnerStepOnlyIsDisabledByDefault() {
        assertFalse(gantt.isExtendOwnerStepOnly());
    }

    @Test
    void moveSubStepFitsNewOwnerDates() {
        addThreeSteps();
        LocalDateTime earlier = T8.minusHours(3);
        SubStep sub = subStep(a, "a1", earlier, T9);
        gantt.addSubStep(sub);

        gantt.moveSubStep(1, sub);

        assertEquals(earlier, b.getStartDate());
        assertEquals(T9, b.getEndDate());
        assertEquals(earlier, gantt.getStepElement("b").getStartDateTime());
        assertEquals(T9, gantt.getStepElement("b").getEndDateTime());
    }

    @Test
    void moveSubStepExtendsNewOwnerDatesWhenExtendOwnerStepOnly() {
        addThreeSteps();
        gantt.setExtendOwnerStepOnly(true);
        LocalDateTime earlier = T8.minusHours(3);
        SubStep sub = subStep(a, "a1", earlier, T9);
        gantt.addSubStep(sub);

        gantt.moveSubStep(1, sub);

        assertEquals(earlier, b.getStartDate());
        assertEquals(T17, b.getEndDate());
        assertEquals(earlier, gantt.getStepElement("b").getStartDateTime());
    }

    @Test
    void moveSubStepWithinOwnerFitsOwnerDates() {
        addThreeSteps();
        SubStep first = subStep(a, "a1", T9, T10);
        SubStep second = subStep(a, "a2", T10, T11);
        gantt.addSubStep(first);
        gantt.addSubStep(second);
        first.setStartDate(T10);
        first.setEndDate(T11);

        gantt.moveSubStep(0, first);

        assertEquals(T10, a.getStartDate());
        assertEquals(T11, a.getEndDate());
        assertEquals(T10, gantt.getStepElement("a").getStartDateTime());
        assertEquals(T11, gantt.getStepElement("a").getEndDateTime());
    }

    @Test
    void moveSubStepWithinOwnerKeepsOwnerDatesWhenExtendOwnerStepOnly() {
        addThreeSteps();
        gantt.setExtendOwnerStepOnly(true);
        SubStep sub = subStep(a, "a1", T9, T10);
        gantt.addSubStep(sub);
        sub.setStartDate(T10);
        sub.setEndDate(T11);

        gantt.moveSubStep(0, sub);

        assertEquals(T8, a.getStartDate());
        assertEquals(T17, a.getEndDate());
    }

    @Test
    void moveSubStepToAnotherOwnerFitsPreviousOwnerDates() {
        addThreeSteps();
        gantt.addSubStep(subStep(a, "a1", T9, T10));
        SubStep moved = subStep(a, "a2", T10, T11);
        gantt.addSubStep(moved);

        gantt.moveSubStep(1, moved);

        assertEquals(T9, a.getStartDate());
        assertEquals(T10, a.getEndDate());
        assertEquals(T10, gantt.getStepElement("a").getEndDateTime());
    }

    @Test
    void moveSubStepToAnotherOwnerKeepsPreviousOwnerDatesWhenExtendOwnerStepOnly() {
        addThreeSteps();
        gantt.setExtendOwnerStepOnly(true);
        gantt.addSubStep(subStep(a, "a1", T9, T10));
        SubStep moved = subStep(a, "a2", T10, T11);
        gantt.addSubStep(moved);

        gantt.moveSubStep(1, moved);

        assertEquals(T8, a.getStartDate());
        assertEquals(T17, a.getEndDate());
    }

    @Test
    void moveSubStepToSameOwnerUpdatesOwnerDates() {
        addThreeSteps();
        SubStep sub = subStep(a, "a1", T9, T10);
        gantt.addSubStep(sub);
        sub.setEndDate(T17.plusHours(2));

        gantt.moveSubStep(0, sub);

        assertSame(a, sub.getOwner());
        assertEquals(List.of("a1"), childElementUids("a"));
        assertEquals(T17.plusHours(2), a.getEndDate());
        assertEquals(T17.plusHours(2), gantt.getStepElement("a").getEndDateTime());
    }

    @Test
    void moveStepWithSubStepDelegatesToMoveSubStep() {
        addThreeSteps();
        SubStep sub = subStep(a, "a1", T9, T10);
        gantt.addSubStep(sub);

        gantt.moveStep(1, sub);

        assertSame(b, sub.getOwner());
        assertEquals(List.of("a1"), childElementUids("b"));
        assertOrder("a", "b", "c");
    }

    @Test
    void moveUnknownSubStepDoesNothing() {
        addThreeSteps();
        SubStep unknown = subStep(a, "unknown", T9, T10);

        gantt.moveSubStep(1, unknown);

        assertSame(a, unknown.getOwner());
        assertEquals(List.of(), childElementUids("b"));
    }

    // sub steps follow a moved owner

    @SuppressWarnings("deprecation")
    @Test
    void updateSubStepsByMovedOwnerShiftsSubSteps() {
        Step owner = step("owner", T9, T11);
        gantt.addStep(owner);
        SubStep first = subStep(owner, "s1", T9, T10);
        SubStep second = subStep(owner, "s2", T10, T11);
        gantt.addSubStep(first);
        gantt.addSubStep(second);

        owner.setStartDate(T9.plusDays(1));
        owner.setEndDate(T11.plusDays(1));
        gantt.updateSubStepsByMovedOwner("owner");

        assertEquals(T9.plusDays(1), first.getStartDate());
        assertEquals(T10.plusDays(1), first.getEndDate());
        assertEquals(T10.plusDays(1), second.getStartDate());
        assertEquals(T11.plusDays(1), second.getEndDate());
        assertEquals(T10.plusDays(1), gantt.getStepElement("s2").getStartDateTime());
    }

    @SuppressWarnings("deprecation")
    @Test
    void updateSubStepsByMovedOwnerWithoutSubSteps() {
        gantt.addStep(step("owner"));
        assertDoesNotThrow(() -> gantt.updateSubStepsByMovedOwner("owner"));
    }

    @Test
    void updateSubStepsByMovedOwnerWithPreviousStartKeepsOffsetToOwner() {
        Step owner = step("owner", T8, T17);
        gantt.addStep(owner);
        SubStep sub = subStep(owner, "s1", T9, T10);
        gantt.addSubStep(sub);

        owner.setStartDate(T8.plusDays(1));
        owner.setEndDate(T17.plusDays(1));
        gantt.updateSubStepsByMovedOwner("owner", T8);

        assertEquals(T9.plusDays(1), sub.getStartDate());
        assertEquals(T10.plusDays(1), sub.getEndDate());
        assertEquals(T9.plusDays(1), gantt.getStepElement("s1").getStartDateTime());
    }

    @Test
    void updateSubStepsByMovedOwnerWithPreviousStartIgnoresUnknownStep() {
        gantt.addStep(step("owner"));

        assertDoesNotThrow(() -> gantt.updateSubStepsByMovedOwner("unknown", T8));
        assertDoesNotThrow(() -> gantt.updateSubStepsByMovedOwner("owner", T8));
    }

    @Test
    void moveStepKeepsSubStepDates() {
        addThreeSteps();
        SubStep sub = subStep(a, "a1", T9, T10);
        gantt.addSubStep(sub);

        gantt.moveStep(2, a);

        assertEquals(T9, sub.getStartDate());
        assertEquals(T10, sub.getEndDate());
    }

    // remove

    @Test
    void removeStep() {
        addThreeSteps();

        assertTrue(gantt.removeStep(b));

        assertOrder("a", "c");
        assertNull(gantt.getStep("b"));
        assertNull(gantt.getStepElement("b"));
    }

    @Test
    void removeStepTwiceReturnsFalse() {
        addThreeSteps();

        assertTrue(gantt.removeStep(b));
        assertFalse(gantt.removeStep(b));
    }

    @Test
    void removeUnknownStepReturnsFalse() {
        addThreeSteps();

        assertFalse(gantt.removeStep(step("unknown")));
        assertFalse(gantt.removeAnyStep("unknown"));
        assertOrder("a", "b", "c");
    }

    @Test
    void removeStepRemovesSubStepElements() {
        addThreeSteps();
        gantt.addSubStep(subStep(a, "a1", T9, T10));

        gantt.removeStep(a);

        assertEquals(List.of(), uids(gantt.getSubStepElements()));
        assertFalse(gantt.contains("a1"));
        assertNull(gantt.getAnyStep("a1"));
    }

    @Test
    void removeStepRemovesSubStepsFromModel() {
        addThreeSteps();
        gantt.addSubStep(subStep(a, "a1", T9, T10));

        gantt.removeStep(a);

        assertEquals(List.of(), stepUids(gantt.getSubSteps()));
        assertNull(gantt.getSubStep("a1"));
    }

    @Test
    void removedStepAddedAgainShowsOnlyNewSubSteps() {
        addThreeSteps();
        gantt.addSubStep(subStep(a, "a1", T9, T10));
        gantt.removeStep(a);

        gantt.addStep(a);
        gantt.addSubStep(subStep(a, "a2", T10, T11));

        assertEquals(List.of("a2"), stepUids(gantt.getSubSteps()));
        assertEquals(List.of("a2"), childElementUids("a"));
    }

    @Test
    void removeStepsWithCollection() {
        addThreeSteps();

        gantt.removeSteps(List.of(a, c));

        assertOrder("b");
    }

    @Test
    void removeStepsWithVarargs() {
        addThreeSteps();

        gantt.removeSteps(a, c);

        assertOrder("b");
    }

    @Test
    void removeStepsWithStream() {
        addThreeSteps();

        gantt.removeSteps(Stream.of(a, c));

        assertOrder("b");
    }

    @Test
    void removeStepsIgnoresUnknownSteps() {
        addThreeSteps();

        gantt.removeSteps(a, step("unknown"));

        assertOrder("b", "c");
    }

    @Test
    void removeStepsWithNullDoesNothing() {
        addThreeSteps();

        gantt.removeSteps((List<Step>) null);
        gantt.removeSteps((Step[]) null);
        gantt.removeSteps((Stream<Step>) null);

        assertOrder("a", "b", "c");
    }

    @Test
    void removeAnyStepWithStepUid() {
        addThreeSteps();

        assertTrue(gantt.removeAnyStep("b"));

        assertOrder("a", "c");
    }

    @Test
    void removeAnyStepWithStep() {
        addThreeSteps();

        assertTrue(gantt.removeAnyStep((GanttStep) b));

        assertOrder("a", "c");
    }

    @Test
    void removeAnyStepWithSubStepUid() {
        addThreeSteps();
        gantt.addSubStep(subStep(a, "a1", T9, T10));
        gantt.addSubStep(subStep(a, "a2", T10, T11));

        assertTrue(gantt.removeAnyStep("a1"));

        assertEquals(List.of("a2"), childElementUids("a"));
        assertNull(gantt.getSubStep("a1"));
        assertOrder("a", "b", "c");
    }

    @Test
    void removeAnyStepWithSubStep() {
        addThreeSteps();
        SubStep sub = subStep(a, "a1", T9, T10);
        gantt.addSubStep(sub);

        assertTrue(gantt.removeAnyStep(sub));

        assertEquals(List.of(), childElementUids("a"));
        assertFalse(gantt.contains(sub));
    }
}
