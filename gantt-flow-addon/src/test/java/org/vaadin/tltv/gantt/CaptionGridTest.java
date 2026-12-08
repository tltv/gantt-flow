package org.vaadin.tltv.gantt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.vaadin.tltv.gantt.TestSteps.step;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.vaadin.tltv.gantt.model.Step;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridTester;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.component.treegrid.TreeGridTester;

/**
 * Tests for the caption {@link Grid} and {@link TreeGrid} that {@link Gantt}
 * keeps in sync with its steps.
 */
class CaptionGridTest extends AttachedGanttTestBase {

    private GanttTester ganttTester;
    private Step a;
    private Step b;
    private Step c;

    @BeforeEach
    void setUpSteps() {
        ganttTester = new GanttTester(gantt);
        a = step("a");
        b = step("b");
        c = step("c");
        gantt.addSteps(a, b, c);
    }

    private void attach(Grid<Step> grid) {
        gantt.getUI().orElseThrow().add(grid);
    }

    private static AtomicInteger countRefreshes(Grid<Step> grid) {
        AtomicInteger refreshes = new AtomicInteger();
        grid.getDataProvider().addDataProviderListener(event -> refreshes.incrementAndGet());
        return refreshes;
    }

    private static List<String> rowUids(GridTester<?, Step> tester) {
        return IntStream.range(0, tester.size()).mapToObj(tester::getRow).map(Step::getUid).toList();
    }

    @Nested
    class CaptionGrid {

        private Grid<Step> grid;
        private GridTester<Grid<Step>, Step> tester;

        @BeforeEach
        void buildGrid() {
            grid = gantt.buildCaptionGrid("Header");
            attach(grid);
            tester = new GridTester<>(grid);
        }

        @Test
        void gridIsAvailableFromGantt() {
            assertSame(grid, gantt.getCaptionGrid());
            assertNull(gantt.getCaptionTreeGrid());
        }

        @Test
        void gridHasSingleResizableCaptionColumn() {
            assertEquals(1, grid.getColumns().size());
            assertEquals("Header", grid.getColumns().get(0).getHeaderText());
            assertTrue(grid.getColumns().get(0).isResizable());
            assertTrue(grid.hasClassName("gantt-caption-grid"));
        }

        @Test
        void rowsMatchSteps() {
            assertEquals(List.of("a", "b", "c"), rowUids(tester));
            assertEquals("b", tester.getLitRendererPropertyValue(1, 0, "caption", String.class));
        }

        @Test
        void addedStepIsShown() {
            gantt.addStep(step("d"));
            gantt.addStep(0, step("e"));

            assertEquals(List.of("e", "a", "b", "c", "d"), rowUids(tester));
        }

        @Test
        void removedStepIsHidden() {
            gantt.removeStep(b);

            assertEquals(List.of("a", "c"), rowUids(tester));
        }

        @Test
        void stepMovedByUserIsShownInNewRow() {
            ganttTester.moveStep("a", "c", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

            assertEquals(List.of("b", "c", "a"), rowUids(tester));
        }

        @Test
        void dataChangesRefreshGrid() {
            AtomicInteger refreshes = countRefreshes(grid);

            gantt.addStep(step("d"));
            gantt.removeStep(a);

            assertEquals(2, refreshes.get());
        }

        @Test
        void removeCaptionGridStopsRefreshingGrid() {
            AtomicInteger refreshes = countRefreshes(grid);
            gantt.removeCaptionGrid();

            gantt.addStep(step("d"));
            gantt.removeStep(a);

            assertNull(gantt.getCaptionGrid());
            assertEquals(0, refreshes.get());
        }

        @Test
        void buildingNewGridReplacesOldOne() {
            AtomicInteger oldGridRefreshes = countRefreshes(grid);
            Grid<Step> newGrid = gantt.buildCaptionGrid("New header");
            attach(newGrid);

            gantt.addStep(step("d"));

            assertNotSame(grid, newGrid);
            assertSame(newGrid, gantt.getCaptionGrid());
            assertEquals(List.of("a", "b", "c", "d"), rowUids(new GridTester<>(newGrid)));
            assertEquals(0, oldGridRefreshes.get());
        }
    }

    @Nested
    class CaptionTreeGrid {

        private TreeGrid<Step> grid;
        private TreeGridTester<TreeGrid<Step>, Step> tester;

        @BeforeEach
        void buildGrid() {
            grid = gantt.buildCaptionTreeGrid("Header");
            attach(grid);
            tester = new TreeGridTester<>(grid);
        }

        /** Adds child steps under the parent in the tree data only, like an application does. */
        private void addChildren(Step parent, Step... children) {
            for (Step child : children) {
                grid.getTreeData().addItem(parent, child);
            }
            grid.getDataProvider().refreshAll();
        }

        @Test
        void treeGridIsAvailableFromGantt() {
            assertSame(grid, gantt.getCaptionGrid());
            assertSame(grid, gantt.getCaptionTreeGrid());
        }

        @Test
        void treeGridHasSingleHierarchyColumn() {
            assertEquals(1, grid.getColumns().size());
            assertEquals("Header", grid.getColumns().get(0).getHeaderText());
            assertTrue(grid.getColumns().get(0).isResizable());
            assertFalse(grid.getColumns().get(0).isSortable());
            assertTrue(grid.hasClassName("gantt-caption-grid"));
        }

        @Test
        void stepsAreRootRows() {
            assertEquals(List.of("a", "b", "c"), rowUids(tester));
            assertEquals("b", tester.getCellText(1, 0));
            assertEquals(List.of(a, b, c), grid.getTreeData().getRootItems());
        }

        @Test
        void expandByUserAddsChildStepsAfterParent() {
            addChildren(a, step("a1"), step("a2"));
            assertTrue(tester.hasChildren(0));

            tester.expand(0);

            assertTrue(tester.isExpanded(0));
            assertEquals(List.of("a", "a1", "a2", "b", "c"), stepUids(gantt.getSteps()));
            assertEquals(List.of("a", "a1", "a2", "b", "c"), uids(gantt.getStepElements()));
            assertEquals(List.of("a", "a1", "a2", "b", "c"), rowUids(tester));
        }

        @Test
        void collapseByUserRemovesChildSteps() {
            addChildren(a, step("a1"), step("a2"));
            tester.expand(0);

            tester.collapse(0);

            assertFalse(tester.isExpanded(0));
            assertEquals(List.of("a", "b", "c"), stepUids(gantt.getSteps()));
            assertEquals(List.of("a", "b", "c"), rowUids(tester));
        }

        @Test
        void expandFromServerAddsChildSteps() {
            addChildren(b, step("b1"));

            grid.expand(b);

            assertEquals(List.of("a", "b", "b1", "c"), stepUids(gantt.getSteps()));
        }

        @Test
        void collapseRemovesWholeExpandedSubTree() {
            Step a1 = step("a1");
            addChildren(a, a1);
            addChildren(a1, step("a1x"));
            tester.expand(0);
            tester.expand(1);
            assertEquals(List.of("a", "a1", "a1x", "b", "c"), stepUids(gantt.getSteps()));

            tester.collapse(0);

            assertEquals(List.of("a", "b", "c"), stepUids(gantt.getSteps()));
        }

        @Test
        void expandByUserAddsOnlyExpandedDescendants() {
            Step a1 = step("a1");
            addChildren(a, a1);
            addChildren(a1, step("a1x"));

            tester.expand(0);

            assertEquals(List.of("a", "a1", "b", "c"), stepUids(gantt.getSteps()));
        }

        @Test
        void ganttExpandAddsWholeSubTree() {
            Step a1 = step("a1");
            addChildren(a, a1);
            addChildren(a1, step("a1x"));

            gantt.expand(a);

            assertEquals(List.of("a", "a1", "a1x", "b", "c"), stepUids(gantt.getSteps()));
        }

        @Test
        void ganttExpandWithoutWholeSubTreeRespectsExpandState() {
            addChildren(a, step("a1"));

            gantt.expand(a, false);

            assertEquals(List.of("a", "b", "c"), stepUids(gantt.getSteps()));
        }

        @Test
        void ganttExpandWithoutTreeGridDoesNothing() {
            addChildren(a, step("a1"));
            gantt.removeCaptionGrid();

            gantt.expand(a);

            assertEquals(List.of("a", "b", "c"), stepUids(gantt.getSteps()));
        }

        @Test
        void addedStepBecomesRootAfterCollapsedSibling() {
            Step d = step("d");

            gantt.addStep(d);

            assertEquals(List.of(a, b, c, d), grid.getTreeData().getRootItems());
            assertEquals(List.of("a", "b", "c", "d"), rowUids(tester));
        }

        @Test
        void addedStepAtFirstIndexBecomesFirstRoot() {
            Step d = step("d");

            gantt.addStep(0, d);

            assertEquals(List.of(d, a, b, c), grid.getTreeData().getRootItems());
        }

        @Test
        void addedStepAfterExpandedParentBecomesItsFirstChild() {
            addChildren(a, step("a1"));
            tester.expand(0);
            Step d = step("d");

            gantt.addStep(1, d);

            assertSame(a, grid.getTreeData().getParent(d));
            assertEquals(List.of("d", "a1"), stepUids(grid.getTreeData().getChildren(a).stream()));
        }

        @Test
        void removedStepIsRemovedFromTreeWithItsChildSteps() {
            addChildren(a, step("a1"));
            tester.expand(0);

            gantt.removeStep(a);

            assertEquals(List.of("b", "c"), stepUids(gantt.getSteps()));
            assertFalse(grid.getTreeData().contains(a));
            assertEquals(List.of("b", "c"), rowUids(tester));
        }

        @Test
        void rootStepMovedByUserChangesRootOrder() {
            ganttTester.moveStep("a", "c", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

            assertEquals(List.of("b", "c", "a"), stepUids(gantt.getSteps()));
            assertEquals(List.of(b, c, a), grid.getTreeData().getRootItems());
            assertEquals(List.of("b", "c", "a"), rowUids(tester));
        }

        @Test
        void expandedParentMovedByUserTakesChildStepsAlong() {
            addChildren(a, step("a1"), step("a2"));
            tester.expand(0);

            ganttTester.moveStep("a", "c", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

            assertEquals(List.of("b", "c", "a", "a1", "a2"), stepUids(gantt.getSteps()));
            assertEquals(List.of("b", "c", "a", "a1", "a2"), uids(gantt.getStepElements()));
            assertEquals(List.of(b, c, a), grid.getTreeData().getRootItems());
        }

        @Test
        void stepMovedByUserIntoOwnSubTreeIsReset() {
            addChildren(a, step("a1"), step("a2"));
            tester.expand(0);

            ganttTester.moveStep("a", "a2", "2026-01-02T08:00:00", "2026-01-02T17:00:00");

            assertEquals(List.of("a", "a1", "a2", "b", "c"), stepUids(gantt.getSteps()));
            assertEquals(List.of("a", "a1", "a2", "b", "c"), uids(gantt.getStepElements()));
            assertEquals(List.of(a, b, c), grid.getTreeData().getRootItems());
        }

        @Test
        void removeCaptionGridStopsUpdatingTreeData() {
            gantt.removeCaptionGrid();

            gantt.addStep(step("d"));

            assertNull(gantt.getCaptionGrid());
            assertNull(gantt.getCaptionTreeGrid());
            assertFalse(grid.getTreeData().contains(gantt.getStep("d")));
        }

        @Disabled("Known bug: removeCaptionGrid() leaves the TreeGrid expand/collapse listeners, "
                + "so the removed grid still adds and removes Gantt steps")
        @Test
        void removedTreeGridNoLongerChangesSteps() {
            addChildren(a, step("a1"));
            gantt.removeCaptionGrid();

            tester.expand(0);

            assertEquals(List.of("a", "b", "c"), stepUids(gantt.getSteps()));
        }
    }
}
