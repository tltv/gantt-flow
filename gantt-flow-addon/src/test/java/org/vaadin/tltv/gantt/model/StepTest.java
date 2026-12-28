package org.vaadin.tltv.gantt.model;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class StepTest {

    @Test
    void predecessor() {
        Step step = new Step();
        assertNull(step.getPredecessor());

        Step predecessor = new Step();
        step.setPredecessor(predecessor);
        assertSame(predecessor, step.getPredecessor());

        step.setPredecessor(null);
        assertNull(step.getPredecessor());
    }

    private static Step step(String uid) {
        Step step = new Step();
        step.setUid(uid);
        return step;
    }

    @Test
    void parent() {
        Step step = step("a1");
        assertNull(step.getParent());

        Step parent = step("a");
        step.setParent(parent);
        assertSame(parent, step.getParent());

        step.setParent(null);
        assertNull(step.getParent());
    }

    @Test
    void stepCantBeItsOwnParent() {
        Step step = step("a");
        assertThrows(IllegalArgumentException.class, () -> step.setParent(step));
    }

    @Test
    void stepCantBeItsOwnAncestor() {
        Step a = step("a");
        Step a1 = step("a1");
        Step a1x = step("a1x");
        a1.setParent(a);
        a1x.setParent(a1);

        assertThrows(IllegalArgumentException.class, () -> a.setParent(a1x));
        assertNull(a.getParent());
    }
}
