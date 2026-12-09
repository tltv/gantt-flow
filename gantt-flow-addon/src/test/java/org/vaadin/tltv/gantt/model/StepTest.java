package org.vaadin.tltv.gantt.model;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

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
}
