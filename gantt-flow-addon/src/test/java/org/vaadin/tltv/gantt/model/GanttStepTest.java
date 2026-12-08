package org.vaadin.tltv.gantt.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class GanttStepTest {

    @Test
    void defaults() {
        Step step = new Step();

        assertNull(step.getIdentifier());
        assertEquals("", step.getUid());
        assertEquals("", step.getCaption());
        assertEquals("", step.getStyleName());
        assertEquals("#A8D9FF", step.getBackgroundColor());
        assertTrue(step.isMovable());
        assertTrue(step.isResizable());
        assertFalse(step.isSubstep());
        assertFalse(step.isShowProgress());
        assertEquals(0d, step.getProgress());
        assertNull(step.getStartDate());
        assertNull(step.getEndDate());
    }

    @Test
    void settersAndGetters() {
        Step step = new Step();
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 2, 8, 0);

        step.setIdentifier(42L);
        step.setUid("uid");
        step.setCaption("caption");
        step.setStyleName("style");
        step.setBackgroundColor("red");
        step.setMovable(false);
        step.setResizable(false);
        step.setStartDate(start);
        step.setEndDate(end);

        assertEquals(42L, step.getIdentifier());
        assertEquals("uid", step.getUid());
        assertEquals("caption", step.getCaption());
        assertEquals("style", step.getStyleName());
        assertEquals("red", step.getBackgroundColor());
        assertFalse(step.isMovable());
        assertFalse(step.isResizable());
        assertEquals(start, step.getStartDate());
        assertEquals(end, step.getEndDate());
    }

    @Test
    void backgroundColorCanBeCleared() {
        Step step = new Step();
        step.setBackgroundColor(null);
        assertNull(step.getBackgroundColor());
    }

    @Test
    void equalsAndHashCodeAreBasedOnUid() {
        Step a = new Step();
        a.setUid("same");
        a.setCaption("a");
        Step b = new Step();
        b.setUid("same");
        b.setCaption("b");
        Step c = new Step();
        c.setUid("other");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertNotEquals(a, null);
        assertNotEquals(a, "same");
        assertEquals(a, a);
    }

    @Test
    void stepAndSubStepWithSameUidAreEqual() {
        Step step = new Step();
        step.setUid("same");
        SubStep subStep = new SubStep(new Step());
        subStep.setUid("same");

        assertEquals(step, subStep);
        assertEquals(subStep, step);
    }

    @Test
    void equalsWithNullUids() {
        Step a = new Step();
        a.setUid(null);
        Step b = new Step();
        b.setUid(null);
        Step c = new Step();
        c.setUid("uid");

        assertEquals(a, b);
        assertNotEquals(a, c);
        assertNotEquals(c, a);
    }
}
