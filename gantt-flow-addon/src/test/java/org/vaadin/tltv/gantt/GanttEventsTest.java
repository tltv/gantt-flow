package org.vaadin.tltv.gantt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.vaadin.tltv.gantt.TestSteps.step;
import static org.vaadin.tltv.gantt.TestSteps.subStep;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.vaadin.tltv.gantt.event.GanttClickEvent;
import org.vaadin.tltv.gantt.event.GanttDataChangeEvent;
import org.vaadin.tltv.gantt.event.GanttDataChangeEvent.DataEvent;
import org.vaadin.tltv.gantt.event.StepClickEvent;
import org.vaadin.tltv.gantt.event.StepMoveEvent;
import org.vaadin.tltv.gantt.event.StepResizeEvent;
import org.vaadin.tltv.gantt.model.GanttTarget;
import org.vaadin.tltv.gantt.model.Step;
import org.vaadin.tltv.gantt.model.SubStep;

import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.shared.Registration;

/**
 * Tests for {@link Gantt} events. Client events are simulated with
 * {@link GanttTester}, which fires the DOM events of the web component.
 */
class GanttEventsTest extends AttachedGanttTestBase {

    private static final LocalDateTime T9 = LocalDateTime.of(2026, 1, 1, 9, 0);
    private static final LocalDateTime T10 = LocalDateTime.of(2026, 1, 1, 10, 0);

    private GanttTester tester;
    private Step a;
    private Step b;
    private Step c;
    private SubStep a1;

    private final List<DataChange> dataChanges = new ArrayList<>();

    record DataChange(DataEvent type, List<String> uids) {
    }

    @BeforeEach
    void setUpSteps() {
        tester = new GanttTester(gantt);
        a = step("a");
        b = step("b");
        c = step("c");
        gantt.addSteps(a, b, c);
        a1 = subStep(a, "a1", T9, T10);
        gantt.addSubStep(a1);
    }

    private Registration recordDataChanges() {
        return gantt.addDataChangeListener(event -> dataChanges
                .add(new DataChange(event.getDataEvent(), stepUids(event.getSteps()))));
    }

    // step move

    @Test
    void moveStepWithinRowUpdatesDates() {
        tester.moveStep("b", "b", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

        assertEquals(LocalDateTime.of(2026, 1, 2, 8, 0), b.getStartDate());
        assertEquals(LocalDateTime.of(2026, 1, 2, 17, 0), b.getEndDate());
        assertEquals(List.of("a", "b", "c"), stepUids(gantt.getSteps()));
    }

    @Test
    void moveStepWithinRowUpdatesElement() {
        tester.moveStep("b", "b", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

        assertEquals(LocalDateTime.of(2026, 1, 2, 8, 0), gantt.getStepElement("b").getStartDateTime());
        assertEquals(LocalDateTime.of(2026, 1, 2, 17, 0), gantt.getStepElement("b").getEndDateTime());
    }

    @Test
    void moveStepToAnotherRowChangesOrder() {
        tester.moveStep("a", "c", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

        assertEquals(List.of("b", "c", "a"), stepUids(gantt.getSteps()));
        assertEquals(List.of("b", "c", "a"), uids(gantt.getStepElements()));
        assertEquals(LocalDateTime.of(2026, 1, 2, 8, 0), a.getStartDate());
    }

    @Test
    void moveStepToAnotherRowKeepsSubStepOffset() {
        // owner a 08:00-17:00 has sub step a1 at 09:00-10:00, moved by one day and one hour
        tester.moveStep("a", "c", "2026-01-02T09:00:00", "2026-01-02T18:00:00");

        assertEquals(List.of("a1"), childElementUids("a"));
        assertEquals(LocalDateTime.of(2026, 1, 2, 10, 0), a1.getStartDate());
        assertEquals(LocalDateTime.of(2026, 1, 2, 11, 0), a1.getEndDate());
        assertEquals(LocalDateTime.of(2026, 1, 2, 10, 0), gantt.getStepElement("a1").getStartDateTime());
    }

    @Test
    void moveStepWithinRowKeepsSubStepOffset() {
        tester.moveStep("a", "a", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

        assertEquals(LocalDateTime.of(2026, 1, 2, 9, 0), a1.getStartDate());
        assertEquals(LocalDateTime.of(2026, 1, 2, 10, 0), a1.getEndDate());
        assertEquals(LocalDateTime.of(2026, 1, 2, 9, 0), gantt.getStepElement("a1").getStartDateTime());
    }

    @Test
    void moveSubStepWithinRowUpdatesElement() {
        tester.moveStep("a1", "a", "2026-01-01T11:00:00", "2026-01-01T12:00:00");

        assertEquals(LocalDateTime.of(2026, 1, 1, 11, 0), gantt.getStepElement("a1").getStartDateTime());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), gantt.getStepElement("a1").getEndDateTime());
    }

    @Test
    void moveSubStepWithinRowFitsOwnerDates() {
        tester.moveStep("a1", "a", "2026-01-01T11:00:00", "2026-01-01T12:00:00");

        assertEquals(LocalDateTime.of(2026, 1, 1, 11, 0), a.getStartDate());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), a.getEndDate());
        assertEquals(LocalDateTime.of(2026, 1, 1, 11, 0), gantt.getStepElement("a").getStartDateTime());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), gantt.getStepElement("a").getEndDateTime());
    }

    @Test
    void moveSubStepWithinRowKeepsOwnerDatesWhenExtendOwnerStepOnly() {
        gantt.setExtendOwnerStepOnly(true);

        tester.moveStep("a1", "a", "2026-01-01T11:00:00", "2026-01-01T12:00:00");

        assertEquals(LocalDateTime.of(2026, 1, 1, 8, 0), a.getStartDate());
        assertEquals(LocalDateTime.of(2026, 1, 1, 17, 0), a.getEndDate());
    }

    @Test
    void moveSubStepToAnotherRowChangesOwner() {
        tester.moveStep("a1", "b", "2026-01-01T11:00:00", "2026-01-01T12:00:00");

        assertSame(b, a1.getOwner());
        assertEquals(List.of(), childElementUids("a"));
        assertEquals(List.of("a1"), childElementUids("b"));
        assertEquals(LocalDateTime.of(2026, 1, 1, 11, 0), a1.getStartDate());
        assertEquals(LocalDateTime.of(2026, 1, 1, 12, 0), a1.getEndDate());
    }

    @Test
    void moveListenerReceivesEvent() {
        List<StepMoveEvent> events = new ArrayList<>();
        gantt.addStepMoveListener(events::add);

        tester.moveStep("a", "c", "2026-01-02T08:00:00", "2026-01-02T17:00:00.000Z");

        assertEquals(1, events.size());
        StepMoveEvent event = events.get(0);
        assertSame(a, event.getAnyStep());
        assertEquals("c", event.getNewUid());
        assertEquals(LocalDateTime.of(2026, 1, 2, 8, 0), event.getStart());
        assertEquals(LocalDateTime.of(2026, 1, 2, 17, 0), event.getEnd());
        assertTrue(event.isFromClient());
        assertSame(gantt, event.getSource());
    }

    @Test
    void ganttClickEventWithoutRowUid() {
        GanttClickEvent event = new GanttClickEvent(gantt, false, 1, "2026-01-02T08:00:00", 2);

        assertEquals(1, event.getIndex());
        assertEquals(LocalDateTime.of(2026, 1, 2, 8, 0), event.getDate());
        assertEquals(2, event.getButton());
        assertNull(event.getRowUid());
    }

    @Test
    void stepClickEventWithoutDate() {
        StepClickEvent event = new StepClickEvent(gantt, false, "a");

        assertEquals("a", event.getAnyStep().getUid());
        assertNull(event.getDate());
    }

    @Test
    void moveEventWithoutNewParentData() {
        StepMoveEvent event = new StepMoveEvent(gantt, false, "a", "c", "2026-01-02T08:00:00",
                "2026-01-02T17:00:00");

        assertEquals("c", event.getNewUid());
        assertEquals(LocalDateTime.of(2026, 1, 2, 8, 0), event.getStart());
        assertFalse(event.isNewParentDecided());
        assertNull(event.getNewParentUid());
    }

    @Test
    void moveListenerReceivesNewParentDecidedByClient() {
        List<StepMoveEvent> events = new ArrayList<>();
        gantt.addStepMoveListener(events::add);

        tester.moveStep("a", "c", "b", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

        assertTrue(events.get(0).isNewParentDecided());
        assertEquals("b", events.get(0).getNewParentUid());
    }

    @Test
    void moveListenerIsCalledAfterModelIsUpdated() {
        List<String> orderInListener = new ArrayList<>();
        gantt.addStepMoveListener(event -> orderInListener.addAll(stepUids(gantt.getSteps())));

        tester.moveStep("a", "c", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

        assertEquals(List.of("b", "c", "a"), orderInListener);
    }

    @Test
    void removedMoveListenerIsNotCalled() {
        List<StepMoveEvent> events = new ArrayList<>();
        Registration registration = gantt.addStepMoveListener(events::add);
        registration.remove();

        tester.moveStep("a", "c", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

        assertTrue(events.isEmpty());
    }

    @Test
    void moveStepToAnotherRowFiresStepMoveDataEvent() {
        recordDataChanges();

        tester.moveStep("a", "c", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

        assertEquals(List.of(new DataChange(DataEvent.STEP_MOVE, List.of("a"))), dataChanges);
    }

    @Test
    void moveStepWithinRowFiresNoDataEvent() {
        recordDataChanges();

        tester.moveStep("a", "a", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

        assertTrue(dataChanges.isEmpty());
    }

    // step resize

    @Test
    void resizeListenerReceivesEvent() {
        List<StepResizeEvent> events = new ArrayList<>();
        gantt.addStepResizeListener(events::add);

        tester.resizeStep("b", "2026-01-01T06:00:00", "2026-01-03T20:00:00");

        assertEquals(1, events.size());
        StepResizeEvent event = events.get(0);
        assertSame(b, event.getAnyStep());
        assertEquals(LocalDateTime.of(2026, 1, 1, 6, 0), event.getStart());
        assertEquals(LocalDateTime.of(2026, 1, 3, 20, 0), event.getEnd());
        assertTrue(event.isFromClient());
    }

    @Test
    void resizeListenerReceivesSubStep() {
        List<StepResizeEvent> events = new ArrayList<>();
        gantt.addStepResizeListener(events::add);

        tester.resizeStep("a1", "2026-01-01T09:00:00", "2026-01-01T12:00:00");

        assertSame(a1, events.get(0).getAnyStep());
    }

    @Test
    void removedResizeListenerIsNotCalled() {
        List<StepResizeEvent> events = new ArrayList<>();
        gantt.addStepResizeListener(events::add).remove();

        tester.resizeStep("b", "2026-01-01T06:00:00", "2026-01-03T20:00:00");

        assertTrue(events.isEmpty());
    }

    // clicks

    @Test
    void stepClickListenerReceivesStep() {
        List<StepClickEvent> events = new ArrayList<>();
        gantt.addStepClickListener(events::add);

        tester.clickStep("b", "2026-01-01T09:30:00");

        assertEquals(1, events.size());
        assertSame(b, events.get(0).getAnyStep());
        assertEquals(1, events.get(0).getIndex());
        assertTrue(events.get(0).isFromClient());
    }

    @Test
    void stepClickListenerReceivesSubStepWithOwnerIndex() {
        List<StepClickEvent> events = new ArrayList<>();
        gantt.addStepClickListener(events::add);

        tester.clickStep("a1", "2026-01-01T09:30:00");

        assertSame(a1, events.get(0).getAnyStep());
        assertEquals(0, events.get(0).getIndex());
    }

    @Test
    void stepClickHasClickedDate() {
        List<StepClickEvent> events = new ArrayList<>();
        gantt.addStepClickListener(events::add);

        tester.clickStep("b", "2026-01-01T09:30:00");

        assertEquals(LocalDateTime.of(2026, 1, 1, 9, 30), events.get(0).getDate());
    }

    @Test
    void ganttClickHasRowUid() {
        List<GanttClickEvent> events = new ArrayList<>();
        gantt.addGanttClickListener(events::add);

        tester.clickBackground(2, "c", "2026-01-05T13:00:00", 0);
        tester.clickBackground(null, null, "2026-01-05T13:00:00", 0);

        assertEquals("c", events.get(0).getRowUid());
        assertNull(events.get(1).getIndex());
        assertNull(events.get(1).getRowUid());
    }

    // context menu

    @Test
    void contextMenuBuilderReceivesTarget() {
        List<GanttTarget> targets = new ArrayList<>();
        ContextMenu contextMenu = gantt.addContextMenu((menu, target) -> {
            targets.add(target);
            menu.removeAll();
            menu.addItem("Item");
        });

        tester.openContextMenu(0, "a", "a1", "2026-01-01T09:30:00");
        tester.openContextMenu(1, "b", null, "2026-01-05T13:00:00");

        assertEquals(List.of(new GanttTarget(0, "a", "a1", LocalDateTime.of(2026, 1, 1, 9, 30)),
                new GanttTarget(1, "b", null, LocalDateTime.of(2026, 1, 5, 13, 0))), targets);
        assertSame(gantt, contextMenu.getTarget());
        assertEquals(1, contextMenu.getItems().size());
    }

    @Test
    void contextMenuTargetIsEmptyOutsideOfContent() {
        List<GanttTarget> targets = new ArrayList<>();
        gantt.addContextMenu((menu, target) -> targets.add(target));

        tester.openContextMenu(null, null, null, null);

        assertEquals(List.of(new GanttTarget(null, null, null, null)), targets);
    }

    @Test
    void removedStepClickListenerIsNotCalled() {
        List<StepClickEvent> events = new ArrayList<>();
        gantt.addStepClickListener(events::add).remove();

        tester.clickStep("b", "2026-01-01T09:30:00");

        assertTrue(events.isEmpty());
    }

    @Test
    void ganttClickListenerReceivesIndexDateAndButton() {
        List<GanttClickEvent> events = new ArrayList<>();
        gantt.addGanttClickListener(events::add);

        tester.clickBackground(2, "c", "2026-01-05T13:00:00", 2);

        assertEquals(1, events.size());
        GanttClickEvent event = events.get(0);
        assertEquals(2, event.getIndex());
        assertEquals(2, event.getButton());
        assertEquals(LocalDateTime.of(2026, 1, 5, 13, 0), event.getDate());
        assertTrue(event.isFromClient());
    }

    @Test
    void removedGanttClickListenerIsNotCalled() {
        List<GanttClickEvent> events = new ArrayList<>();
        gantt.addGanttClickListener(events::add).remove();

        tester.clickBackground(0, "a", "2026-01-05T13:00:00", 0);

        assertTrue(events.isEmpty());
    }

    // data change events from the API

    @Test
    void addStepsFiresOneStepAddEvent() {
        recordDataChanges();

        gantt.addSteps(step("d"), step("e"));

        assertEquals(List.of(new DataChange(DataEvent.STEP_ADD, List.of("d", "e"))), dataChanges);
    }

    @Test
    void addStepFiresStepAddEvent() {
        recordDataChanges();

        gantt.addStep(step("d"));
        gantt.addStep(0, step("e"));

        assertEquals(List.of(new DataChange(DataEvent.STEP_ADD, List.of("d")),
                new DataChange(DataEvent.STEP_ADD, List.of("e"))), dataChanges);
    }

    @Test
    void addExistingStepAtIndexFiresNoEvent() {
        recordDataChanges();

        gantt.addStep(2, a);

        assertTrue(dataChanges.isEmpty());
    }

    @Test
    void dataChangeEventIsFromServer() {
        List<GanttDataChangeEvent> events = new ArrayList<>();
        gantt.addDataChangeListener(events::add);

        gantt.addStep(step("d"));

        assertFalse(events.get(0).isFromClient());
        assertSame(gantt, events.get(0).getSource());
    }

    @Test
    void programmaticMoveFiresNoEvent() {
        recordDataChanges();

        gantt.moveStep(2, a);

        assertTrue(dataChanges.isEmpty());
    }

    @Test
    void addSubStepFiresNoEvent() {
        recordDataChanges();

        gantt.addSubStep(subStep(b, "b1", T9, T10));

        assertTrue(dataChanges.isEmpty());
    }

    @Test
    void removeStepFiresStepRemoveEvent() {
        recordDataChanges();

        gantt.removeStep(b);

        assertEquals(List.of(new DataChange(DataEvent.STEP_REMOVE, List.of("b"))), dataChanges);
    }

    @Test
    void removeStepsFiresEventPerStep() {
        recordDataChanges();

        gantt.removeSteps(a, c);

        assertEquals(List.of(new DataChange(DataEvent.STEP_REMOVE, List.of("a")),
                new DataChange(DataEvent.STEP_REMOVE, List.of("c"))), dataChanges);
    }

    @Test
    void removeSubStepFiresNoEvent() {
        recordDataChanges();

        gantt.removeAnyStep("a1");
        gantt.removeAnyStep(subStep(a, "unknown", T9, T10));

        assertTrue(dataChanges.isEmpty());
    }

    @Test
    void removeUnknownStepFiresNoEvent() {
        recordDataChanges();

        gantt.removeAnyStep("unknown");

        assertTrue(dataChanges.isEmpty());
    }

    @Test
    void removedDataChangeListenerIsNotCalled() {
        recordDataChanges().remove();

        gantt.addStep(step("d"));
        gantt.removeStep(a);

        assertTrue(dataChanges.isEmpty());
    }
}
