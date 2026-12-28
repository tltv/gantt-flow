package org.vaadin.tltv.gantt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.vaadin.tltv.gantt.TestSteps.step;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.vaadin.tltv.gantt.event.GanttDataChangeEvent.DataEvent;
import org.vaadin.tltv.gantt.model.Step;

import com.vaadin.flow.component.treegrid.TreeGrid;

/**
 * Tests for the step hierarchy: {@link Step#getParent()} without a caption
 * {@link TreeGrid}, and the tree data of the caption {@link TreeGrid} with it.
 */
class StepParentTest extends AttachedGanttTestBase {

    private static Step child(String uid, Step parent) {
        Step step = step(uid);
        step.setParent(parent);
        return step;
    }

    private void moveByUser(String uid, String newUid) {
        new GanttTester(gantt).moveStep(uid, newUid, "2026-01-02T08:00:00", "2026-01-02T17:00:00");
    }

    private void moveByUser(String uid, String newUid, String newParentUid) {
        new GanttTester(gantt).moveStep(uid, newUid, newParentUid, "2026-01-02T08:00:00", "2026-01-02T17:00:00");
    }

    private void assertOrder(String... expected) {
        assertEquals(List.of(expected), stepUids(gantt.getSteps()), "step order");
        assertEquals(List.of(expected), uids(gantt.getStepElements()), "element order");
    }

    @Nested
    class WithoutTreeGrid {

        @Test
        void stepElementsGetParentUidFromParentField() {
            Step a = step("a");
            Step a1 = child("a1", a);
            gantt.addSteps(a, a1, child("a1x", a1));

            assertNull(gantt.getStepElement("a").getParentUid());
            assertEquals("a", gantt.getStepElement("a1").getParentUid());
            assertEquals("a1", gantt.getStepElement("a1x").getParentUid());
        }

        @Test
        void parentNotInGanttIsLeftOut() {
            gantt.addSteps(child("a1", step("a")));

            assertNull(gantt.getStepElement("a1").getParentUid());
        }

        @Test
        void refreshShowsChangedParent() {
            Step a = step("a");
            Step b = step("b");
            gantt.addSteps(a, b);

            b.setParent(a);
            gantt.refresh("b");

            assertEquals("a", gantt.getStepElement("b").getParentUid());
        }

        @Test
        void branchMovedDownByUser() {
            Step a = step("a");
            Step a1 = child("a1", a);
            gantt.addSteps(a, a1, child("a1x", a1), step("b"), step("c"));

            moveByUser("a", "b");

            assertOrder("b", "a", "a1", "a1x", "c");
            assertEquals("a", gantt.getStepElement("a1").getParentUid());
            assertEquals("a1", gantt.getStepElement("a1x").getParentUid());
        }

        @Test
        void branchMovedUpByUser() {
            Step b = step("b");
            gantt.addSteps(step("a"), b, child("b1", b), child("b2", b), step("c"));

            moveByUser("b", "a");

            assertOrder("b", "b1", "b2", "a", "c");
        }

        @Test
        void childMovedByUserKeepsParentWithoutLiveRowReordering() {
            Step a = step("a");
            Step a1 = child("a1", a);
            gantt.addSteps(a, a1, step("b"));

            moveByUser("a1", "b");

            assertOrder("a", "b", "a1");
            assertSame(a, a1.getParent());
        }

        @Test
        void clientDecidedParentIsSet() {
            Step a = step("a");
            Step a1 = child("a1", a);
            Step b = step("b");
            gantt.addSteps(a, a1, b, step("c"));

            moveByUser("a1", "c", null);
            assertOrder("a", "b", "c", "a1");
            assertNull(a1.getParent());
            assertNull(gantt.getStepElement("a1").getParentUid());

            moveByUser("a1", "c", "b");
            assertOrder("a", "b", "a1", "c");
            assertSame(b, a1.getParent());
            assertEquals("b", gantt.getStepElement("a1").getParentUid());
        }

        @Test
        void moveIntoOwnBranchIsRejected() {
            Step a = step("a");
            Step a1 = child("a1", a);
            gantt.addSteps(a, a1, child("a2", a), step("b"));
            List<DataEvent> events = new ArrayList<>();
            gantt.addDataChangeListener(event -> events.add(event.getDataEvent()));

            moveByUser("a", "a2", "a1");

            assertOrder("a", "a1", "a2", "b");
            assertNull(a.getParent());
            assertTrue(events.isEmpty());
        }

        @Test
        void userMoveFiresStepMoveDataEvent() {
            Step a = step("a");
            gantt.addSteps(a, child("a1", a), step("b"));
            List<DataEvent> events = new ArrayList<>();
            gantt.addDataChangeListener(event -> events.add(event.getDataEvent()));

            moveByUser("a", "b");

            assertEquals(List.of(DataEvent.STEP_MOVE), events);
        }
    }

    @Nested
    class WithTreeGrid {

        @Test
        void parentIsSyncedFromTreeData() {
            Step a = step("a");
            Step b = step("b");
            gantt.addSteps(a, b);
            TreeGrid<Step> grid = gantt.buildCaptionTreeGrid("Header");
            Step a1 = child("a1", b);
            grid.getTreeData().addItem(a, a1);
            grid.getDataProvider().refreshAll();
            grid.expand(a);

            assertSame(a, a1.getParent());
            assertEquals("a", gantt.getStepElement("a1").getParentUid());
        }

        @Test
        void parentOfCollapsedChildIsSynced() {
            Step a = step("a");
            Step b = step("b");
            gantt.addSteps(a, b);
            TreeGrid<Step> grid = gantt.buildCaptionTreeGrid("Header");
            Step a1 = child("a1", b);
            grid.getTreeData().addItem(a, a1);
            gantt.addStep(step("c"));

            assertSame(a, a1.getParent());
        }

        @Test
        void parentIsSyncedAfterUserMove() {
            Step a = step("a");
            Step b = step("b");
            gantt.addSteps(a, b, step("c"));
            TreeGrid<Step> grid = gantt.buildCaptionTreeGrid("Header");
            Step b1 = step("b1");
            grid.getTreeData().addItem(b, b1);
            grid.expand(b);

            moveByUser("b1", "a", null);

            assertNull(b1.getParent());
            assertNull(grid.getTreeData().getParent(b1));
        }

        @Test
        void parentsAreSyncedWhenTreeIsTurnedAround() {
            Step a = step("a");
            gantt.addSteps(a);
            TreeGrid<Step> grid = gantt.buildCaptionTreeGrid("Header");
            Step a1 = step("a1");
            grid.getTreeData().addItem(a, a1);
            grid.expand(a);
            assertSame(a, a1.getParent());

            // the app makes the child the parent directly in the tree data
            grid.getTreeData().setParent(a1, null);
            grid.getTreeData().setParent(a, a1);
            gantt.addStep(step("b"));

            assertNull(a1.getParent());
            assertSame(a1, a.getParent());
        }

        @Test
        void parentSetToStepInGanttIsIgnored() {
            Step a = step("a");
            Step b = step("b");
            gantt.addSteps(a, b);
            gantt.buildCaptionTreeGrid("Header");

            b.setParent(a);
            gantt.refresh("b");

            assertNull(gantt.getStepElement("b").getParentUid());
            gantt.addStep(step("c"));
            assertNull(b.getParent());
        }

        @Test
        void stepsAreFlatAfterRemovingTreeGrid() {
            Step a = step("a");
            Step a1 = child("a1", a);
            gantt.addSteps(a, a1);
            TreeGrid<Step> grid = gantt.buildCaptionTreeGrid("Header");
            Step a1x = step("a1x");
            grid.getTreeData().addItem(a1, a1x);
            grid.collapse(a1);
            gantt.addStep(step("b"));
            assertSame(a1, a1x.getParent());

            gantt.removeCaptionGrid();

            assertNull(a1.getParent());
            assertNull(a1x.getParent());
            assertNull(gantt.getStepElement("a1").getParentUid());
        }

        @Test
        void treeIsBuiltFromParentFields() {
            Step a = step("a");
            Step a1 = child("a1", a);
            Step a1x = child("a1x", a1);
            gantt.addSteps(a, a1, a1x, step("b"));

            TreeGrid<Step> grid = gantt.buildCaptionTreeGrid("Header");

            assertEquals(a, grid.getTreeData().getRootItems().get(0));
            assertEquals(List.of(a1), grid.getTreeData().getChildren(a));
            assertEquals(List.of(a1x), grid.getTreeData().getChildren(a1));
            assertTrue(grid.isExpanded(a));
            assertTrue(grid.isExpanded(a1));
            assertOrder("a", "a1", "a1x", "b");
            assertEquals("a1", gantt.getStepElement("a1x").getParentUid());
            assertSame(a, a1.getParent());
            assertSame(a1, a1x.getParent());
        }

        @Test
        void stepsAreReorderedToTreeOrder() {
            Step a = step("a");
            gantt.addSteps(a, step("b"), child("a1", a));

            gantt.buildCaptionTreeGrid("Header");

            assertOrder("a", "a1", "b");
        }

        @Test
        void parentAfterTheStepMakesItRoot() {
            Step b = step("b");
            Step a1 = child("a1", b);
            gantt.addSteps(a1, b);

            TreeGrid<Step> grid = gantt.buildCaptionTreeGrid("Header");

            assertNull(grid.getTreeData().getParent(a1));
            assertNull(a1.getParent());
            assertOrder("a1", "b");
        }
    }
}
