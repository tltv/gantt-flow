package org.vaadin.tltv.gantt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.vaadin.tltv.gantt.TestSteps.step;
import static org.vaadin.tltv.gantt.TestSteps.subStep;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.model.Step;
import org.vaadin.tltv.gantt.model.SubStep;

/**
 * Tests for the signal-backed step model of {@link Gantt}. These APIs work
 * without attaching the component.
 */
class GanttSignalTest {

    private static final LocalDateTime T9 = LocalDateTime.of(2026, 1, 1, 9, 0);
    private static final LocalDateTime T10 = LocalDateTime.of(2026, 1, 1, 10, 0);

    private final Gantt gantt = new Gantt();

    @Test
    void addStepsFromStreamUpdatesSignalBackedModel() {
        Step first = step("first");
        Step second = step("second");

        gantt.addSteps(Stream.of(first, second));

        assertEquals(List.of(first, second), gantt.getStepsList());
        assertTrue(gantt.contains(first.getUid()));
        assertSame(second, gantt.getStep("second"));
    }

    @Test
    void addStepsFromCollection() {
        gantt.addSteps(List.of(step("a"), step("b")));

        assertEquals(List.of("a", "b"), uids(gantt.getSteps()));
    }

    @Test
    void addStepsFromVarargs() {
        gantt.addSteps(step("a"), step("b"));

        assertEquals(List.of("a", "b"), uids(gantt.getSteps()));
    }

    @Test
    void addStepsWithNullDoesNothing() {
        gantt.addSteps((List<Step>) null);
        gantt.addSteps((Step[]) null);
        gantt.addSteps((Stream<Step>) null);

        assertEquals(List.of(), gantt.getStepsList());
    }

    @Test
    void addStepAppends() {
        gantt.addStep(step("a"));
        gantt.addStep(step("b"));

        assertEquals(List.of("a", "b"), uids(gantt.getSteps()));
    }

    @Test
    void addStepAtIndex() {
        gantt.addSteps(step("a"), step("c"));

        gantt.addStep(1, step("b"));

        assertEquals(List.of("a", "b", "c"), uids(gantt.getSteps()));
    }

    @Test
    void uidIsGeneratedForStepWithoutUid() {
        Step emptyUid = step("");
        Step nullUid = step(null);

        gantt.addSteps(emptyUid, nullUid);

        assertFalse(emptyUid.getUid().isEmpty());
        assertNotNull(nullUid.getUid());
        assertFalse(emptyUid.getUid().equals(nullUid.getUid()));
        assertSame(emptyUid, gantt.getStep(emptyUid.getUid()));
    }

    @Test
    void uidIsGeneratedForStepAddedAtIndex() {
        gantt.addStep(step("a"));
        Step noUid = step("");

        gantt.addStep(0, noUid);

        assertFalse(noUid.getUid().isEmpty());
        assertEquals(0, gantt.indexOf(noUid));
    }

    @Test
    void uidIsGeneratedForSubStepWithoutUid() {
        Step owner = step("owner");
        gantt.addStep(owner);
        SubStep sub = subStep(owner, "", T9, T10);

        gantt.addSubStep(sub);

        assertFalse(sub.getUid().isEmpty());
        assertSame(sub, gantt.getSubStep(sub.getUid()));
    }

    @Test
    void explicitUidIsKept() {
        Step step = step("explicit");
        gantt.addStep(step);
        assertEquals("explicit", step.getUid());
    }

    @Test
    void lookupsByUid() {
        Step owner = step("owner");
        gantt.addStep(owner);
        SubStep sub = subStep(owner, "sub", T9, T10);
        gantt.addSubStep(sub);

        assertSame(owner, gantt.getStep("owner"));
        assertNull(gantt.getStep("sub"));
        assertSame(sub, gantt.getSubStep("sub"));
        assertNull(gantt.getSubStep("owner"));
        assertSame(owner, gantt.getAnyStep("owner"));
        assertSame(sub, gantt.getAnyStep("sub"));
        assertNull(gantt.getStep("unknown"));
        assertNull(gantt.getSubStep("unknown"));
        assertNull(gantt.getAnyStep("unknown"));
    }

    @Test
    void containsByUidAndType() {
        Step owner = step("owner");
        gantt.addStep(owner);
        SubStep sub = subStep(owner, "sub", T9, T10);
        gantt.addSubStep(sub);

        assertTrue(gantt.contains("owner"));
        assertTrue(gantt.contains("sub"));
        assertFalse(gantt.contains("unknown"));

        assertTrue(gantt.contains(step("owner")));
        assertFalse(gantt.contains(step("sub")));
        assertFalse(gantt.contains(step("unknown")));

        assertTrue(gantt.contains(subStep(owner, "sub", T9, T10)));
        assertFalse(gantt.contains(subStep(owner, "owner", T9, T10)));
    }

    @Test
    void indexOf() {
        Step a = step("a");
        Step b = step("b");
        gantt.addSteps(a, b);
        gantt.addSubStep(subStep(b, "b1", T9, T10));

        assertEquals(0, gantt.indexOf(a));
        assertEquals(1, gantt.indexOf(b));
        assertEquals(1, gantt.indexOf("b"));
        assertEquals(1, gantt.indexOf("b1"), "sub step index is the owner's index");
    }

    @Test
    void flatStepsAndSubSteps() {
        Step a = step("a");
        Step b = step("b");
        Step c = step("c");
        gantt.addSteps(a, b, c);
        gantt.addSubStep(subStep(a, "a1", T9, T10));
        gantt.addSubStep(subStep(a, "a2", T9, T10));
        gantt.addSubStep(subStep(c, "c1", T9, T10));

        assertEquals(List.of("a", "a1", "a2", "b", "c", "c1"), uids(gantt.getFlatSteps()));
        assertEquals(List.of("a1", "a2", "c1"), uids(gantt.getSubSteps()).stream().sorted().toList());
        assertEquals(List.of("a", "b", "c"), uids(gantt.getSteps()));
    }

    @Test
    void movingSubstepToOwnerWithoutSubstepsCreatesTargetSignal() {
        Step originalOwner = step("original");
        Step targetOwner = step("target");
        gantt.addSteps(originalOwner, targetOwner);

        SubStep subStep = new SubStep(originalOwner);
        subStep.setUid("sub");
        subStep.setStartDate(T9);
        subStep.setEndDate(T10);
        gantt.addSubStep(subStep);

        gantt.moveSubStep(1, subStep);

        assertSame(targetOwner, subStep.getOwner());
        assertEquals(List.of(subStep), gantt.getSubSteps().toList());
        assertSame(subStep, gantt.getSubStep("sub"));
    }

    @Test
    void removingStepUpdatesSignalBackedModel() {
        Step first = step("first");
        Step second = step("second");
        gantt.addSteps(first, second);

        assertTrue(gantt.removeStep(first));

        assertEquals(List.of(second), gantt.getStepsList());
        assertFalse(gantt.contains("first"));
    }

    @Test
    void movingStepUpdatesSignalBackedModel() {
        gantt.addSteps(step("a"), step("b"), step("c"));

        gantt.moveStep(2, gantt.getStep("a"));

        assertEquals(List.of("b", "c", "a"), uids(gantt.getSteps()));
    }

    @Test
    void updateSubStepsByMovedOwnerWithPreviousStartWorksDetached() {
        Step owner = step("owner");
        gantt.addStep(owner);
        SubStep sub = subStep(owner, "sub", T9, T10);
        gantt.addSubStep(sub);
        LocalDateTime previousStart = owner.getStartDate();

        owner.setStartDate(previousStart.plusDays(2));
        gantt.updateSubStepsByMovedOwner("owner", previousStart);

        assertEquals(T9.plusDays(2), sub.getStartDate());
        assertEquals(T10.plusDays(2), sub.getEndDate());
    }

    private static List<String> uids(Stream<? extends GanttStep> steps) {
        return steps.map(GanttStep::getUid).collect(Collectors.toList());
    }
}
