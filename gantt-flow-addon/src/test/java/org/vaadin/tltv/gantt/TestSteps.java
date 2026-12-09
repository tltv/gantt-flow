package org.vaadin.tltv.gantt;

import java.time.LocalDateTime;

import org.vaadin.tltv.gantt.model.Step;
import org.vaadin.tltv.gantt.model.SubStep;

/**
 * Factory helpers for test steps.
 */
public final class TestSteps {

    public static final LocalDateTime DEFAULT_START = LocalDateTime.of(2026, 1, 1, 8, 0);
    public static final LocalDateTime DEFAULT_END = LocalDateTime.of(2026, 1, 1, 17, 0);

    private TestSteps() {
    }

    public static Step step(String uid) {
        return step(uid, DEFAULT_START, DEFAULT_END);
    }

    public static Step step(String uid, LocalDateTime start, LocalDateTime end) {
        Step step = new Step();
        step.setUid(uid);
        step.setCaption(uid);
        step.setStartDate(start);
        step.setEndDate(end);
        return step;
    }

    public static SubStep subStep(Step owner, String uid, LocalDateTime start, LocalDateTime end) {
        SubStep subStep = new SubStep(owner);
        subStep.setUid(uid);
        subStep.setCaption(uid);
        subStep.setStartDate(start);
        subStep.setEndDate(end);
        return subStep;
    }
}
