package org.vaadin.tltv.gantt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.vaadin.tltv.gantt.TestSteps.step;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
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
    void setUpTester() {
        ganttTester = new GanttTester(gantt);
    }

    private void addDefaultSteps() {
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
            addDefaultSteps();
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
            addDefaultSteps();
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
        void subStepsOfChildStepSurviveCollapseAndExpand() {
            Step a1 = step("a1");
            addChildren(a, a1);
            tester.expand(0);
            gantt.addSubStep(TestSteps.subStep(a1, "a1-sub", a1.getStartDate(), a1.getEndDate()));

            tester.collapse(0);
            tester.expand(0);

            assertSame(a1, gantt.getSubStep("a1-sub").getOwner());
            assertEquals(List.of("a1-sub"), childElementUids("a1"));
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
        void appendedStepsBecomeRootsAfterExpandedBranch() {
            Step c1 = step("c1");
            addChildren(c, c1);
            grid.expand(c);

            Step d = step("d");
            gantt.addStep(d);
            Step e = step("e");
            Step f = step("f");
            gantt.addSteps(e, f);

            assertEquals(List.of(a, b, c, d, e, f), grid.getTreeData().getRootItems());
            assertEquals(List.of(c1), grid.getTreeData().getChildren(c));
            assertEquals(List.of(a, b, c, c1, d, e, f), gantt.getStepsList());
            assertNull(gantt.getStepElement("d").getParentUid());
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
        void removeCaptionGridStopsUpdatingTreeData() {
            gantt.removeCaptionGrid();

            gantt.addStep(step("d"));

            assertNull(gantt.getCaptionGrid());
            assertNull(gantt.getCaptionTreeGrid());
            assertFalse(grid.getTreeData().contains(gantt.getStep("d")));
        }

        @Test
        void childStepElementsGetParentUid() {
            Step a1 = step("a1");
            addChildren(a, a1);
            addChildren(a1, step("a1x"));
            tester.expand(0);
            tester.expand(1);

            assertNull(gantt.getStepElement("a").getParentUid());
            assertEquals("a", gantt.getStepElement("a1").getParentUid());
            assertEquals("a1", gantt.getStepElement("a1x").getParentUid());
        }

        @Test
        void stepAddedAfterExpandedParentGetsParentUid() {
            addChildren(a, step("a1"));
            tester.expand(0);
            Step d = step("d");

            gantt.addStep(1, d);

            assertEquals("a", gantt.getStepElement("d").getParentUid());
        }

        @Test
        void removeCaptionGridClearsParentUid() {
            addChildren(a, step("a1"));
            tester.expand(0);

            gantt.removeCaptionGrid();

            assertNull(gantt.getStepElement("a1").getParentUid());
        }

        @Test
        void removedTreeGridNoLongerChangesSteps() {
            addChildren(a, step("a1"));
            gantt.removeCaptionGrid();

            tester.expand(0);

            assertEquals(List.of("a", "b", "c"), stepUids(gantt.getSteps()));
        }

        @Test
        void collapseInRemovedTreeGridKeepsSteps() {
            addChildren(a, step("a1"));
            tester.expand(0);
            gantt.removeCaptionGrid();

            tester.collapse(0);

            assertEquals(List.of("a", "a1", "b", "c"), stepUids(gantt.getSteps()));
        }
    }

    /**
     * User moves in a caption {@link TreeGrid}. Each test starts with
     * {@link #startWithTree(String...)}, moves one step with
     * {@link #moveByUser(String, String)} and checks the outcome with
     * {@link #expectedFlatOrder(String...)}.
     */
    @Nested
    class TreeGridMoves {

        private TreeGrid<Step> grid;
        private TreeGridTester<TreeGrid<Step>, Step> tester;
        private final Map<String, Step> steps = new HashMap<>();
        private final Map<String, String> expectedParents = new HashMap<>();

        @BeforeEach
        void buildGrid() {
            grid = gantt.buildCaptionTreeGrid("Header");
            attach(grid);
            tester = new TreeGridTester<>(grid);
        }

        /**
         * Builds the starting tree from its flat order and expands every parent. The
         * parent of a step is the earlier step whose uid is the longest prefix of its
         * uid: "a1" is a child of "a", and "a1x" is a child of "a1". Other steps are
         * root steps.
         */
        private void startWithTree(String... flatOrder) {
            List<Step> parents = new ArrayList<>();
            for (String uid : flatOrder) {
                String parentUid = parentByName(uid);
                Step step = step(uid);
                steps.put(uid, step);
                expectedParents.put(uid, parentUid);
                if (parentUid == null) {
                    gantt.addStep(step);
                } else {
                    Step parent = steps.get(parentUid);
                    grid.getTreeData().addItem(parent, step);
                    if (!parents.contains(parent)) {
                        parents.add(parent);
                    }
                }
            }
            grid.getDataProvider().refreshAll();
            parents.forEach(grid::expand);
            expectedFlatOrder(flatOrder);
        }

        private String parentByName(String uid) {
            return steps.keySet().stream().filter(uid::startsWith)
                    .max(Comparator.comparingInt(String::length)).orElse(null);
        }

        /** Simulates the user dragging the step to the row of the step with newUid. */
        private void moveByUser(String uid, String newUid) {
            ganttTester.moveStep(uid, newUid, "2026-01-02T08:00:00", "2026-01-02T17:00:00");
        }

        /**
         * Simulates the user dragging the step with live row reordering: the
         * client decides the new parent, null for a root step.
         */
        private void moveByUser(String uid, String newUid, String newParentUid) {
            ganttTester.moveStep(uid, newUid, newParentUid, "2026-01-02T08:00:00", "2026-01-02T17:00:00");
        }

        /**
         * Declares that the step has a new parent after the move. Call before
         * {@link #expectedFlatOrder(String...)}. A null parent means a root step.
         */
        private void expectNewParent(String uid, String parentUid) {
            expectedParents.put(uid, parentUid);
        }

        /**
         * Asserts the order of the Gantt steps, the step elements and the tree grid
         * rows, and that every step has its starting parent unless declared otherwise
         * with {@link #expectNewParent(String, String)}.
         */
        private void expectedFlatOrder(String... expected) {
            List<String> order = List.of(expected);
            assertEquals(order, stepUids(gantt.getSteps()), "step order");
            assertEquals(order, uids(gantt.getStepElements()), "element order");
            assertEquals(order, rowUids(tester), "tree grid row order");
            for (String uid : expected) {
                Step parent = grid.getTreeData().getParent(steps.get(uid));
                assertEquals(expectedParents.get(uid), parent == null ? null : parent.getUid(), "parent of " + uid);
                assertEquals(expectedParents.get(uid), gantt.getStepElement(uid).getParentUid(),
                        "parentuid of " + uid);
            }
        }

        // root steps

        @Test
        void collapsedFirstMovedLast() {
            startWithTree("a", "b", "c");
            moveByUser("a", "c");
            expectedFlatOrder("b", "c", "a");
        }

        @Test
        void expandedFirstMovedSecond() {
            startWithTree("a", "a1", "a2", "b", "c", "d");
            moveByUser("a", "b");
            expectedFlatOrder("b", "a", "a1", "a2", "c", "d");
        }

        @Test
        void expandedFirstMovedSecondLast() {
            startWithTree("a", "a1", "a2", "b", "c", "d");
            moveByUser("a", "c");
            expectedFlatOrder("b", "c", "a", "a1", "a2", "d");
        }

        @Test
        void expandedFirstMovedLast() {
            startWithTree("a", "a1", "a2", "b", "c", "d");
            moveByUser("a", "d");
            expectedFlatOrder("b", "c", "d", "a", "a1", "a2");
        }

        @Test
        void expandedSecondMovedFirst() {
            startWithTree("a", "b", "b1", "b2", "c", "d");
            moveByUser("b", "a");
            expectedFlatOrder("b", "b1", "b2", "a", "c", "d");
        }

        @Test
        void expandedSecondMovedSecondLast() {
            startWithTree("a", "b", "b1", "b2", "c", "d");
            moveByUser("b", "c");
            expectedFlatOrder("a", "c", "b", "b1", "b2", "d");
        }

        @Test
        void expandedSecondMovedLast() {
            startWithTree("a", "b", "b1", "b2", "c", "d");
            moveByUser("b", "d");
            expectedFlatOrder("a", "c", "d", "b", "b1", "b2");
        }

        @Test
        void expandedSecondLastMovedFirst() {
            startWithTree("a", "b", "c", "c1", "c2", "d");
            moveByUser("c", "a");
            expectedFlatOrder("c", "c1", "c2", "a", "b", "d");
        }

        @Test
        void expandedSecondLastMovedSecond() {
            startWithTree("a", "b", "c", "c1", "c2", "d");
            moveByUser("c", "b");
            expectedFlatOrder("a", "c", "c1", "c2", "b", "d");
        }

        @Test
        void expandedLastMovedFirst() {
            startWithTree("a", "b", "c", "d", "d1", "d2");
            moveByUser("d", "a");
            expectedFlatOrder("d", "d1", "d2", "a", "b", "c");
        }

        @Test
        void expandedLastMovedSecondLast() {
            startWithTree("a", "b", "c", "d", "d1", "d2");
            moveByUser("d", "c");
            expectedFlatOrder("a", "b", "d", "d1", "d2", "c");
        }

        // deeper hierarchy

        @Test
        void parentWithExpandedChildMovedLast() {
            startWithTree("a", "a1", "a1x", "a2", "b", "c", "d");
            moveByUser("a", "d");
            expectedFlatOrder("b", "c", "d", "a", "a1", "a1x", "a2");
        }

        @Test
        void parentWithExpandedChildMovedFirst() {
            startWithTree("a", "b", "c", "c1", "c1x", "c2", "d");
            moveByUser("c", "a");
            expectedFlatOrder("c", "c1", "c1x", "c2", "a", "b", "d");
        }

        @Test
        void expandedChildMovedAfterSibling() {
            startWithTree("a", "a1", "a1x", "a2", "b", "c", "d");
            moveByUser("a1", "a2");
            expectedFlatOrder("a", "a2", "a1", "a1x", "b", "c", "d");
        }

        @Test
        void rootMovedBetweenChildStepsBecomesChild() {
            startWithTree("a", "a1", "a2", "b", "c", "d");
            moveByUser("d", "a2");
            expectNewParent("d", "a");
            expectedFlatOrder("a", "a1", "d", "a2", "b", "c");
        }

        @Test
        void rootMovedRightAfterExpandedParentBecomesFirstChild() {
            startWithTree("a", "a1", "a2", "b", "c", "d");
            moveByUser("d", "a1");
            expectNewParent("d", "a");
            expectedFlatOrder("a", "d", "a1", "a2", "b", "c");
        }

        @Test
        void childMovedToRootLevelBecomesRoot() {
            startWithTree("a", "a1", "a2", "b", "c", "d");
            moveByUser("a1", "c");
            expectNewParent("a1", null);
            expectedFlatOrder("a", "a2", "b", "c", "a1", "d");
        }

        @Test
        void expandedParentMovedIntoAnotherParent() {
            startWithTree("a", "a1", "a2", "b", "c", "c1", "c2", "d");
            moveByUser("a", "c1");
            expectNewParent("a", "c");
            expectedFlatOrder("b", "c", "c1", "a", "a1", "a2", "c2", "d");
        }

        @Test
        void expandedParentMovedBelowLastBranchBecomesLastRoot() {
            startWithTree("a", "a1", "a1x", "b", "c", "c1", "c1x");
            moveByUser("a", "c1x");
            expectedFlatOrder("b", "c", "c1", "c1x", "a", "a1", "a1x");
        }

        @Test
        void childMovedBelowLastBranchBecomesLastRoot() {
            startWithTree("a", "a1", "a2", "b", "c", "c1");
            moveByUser("a1", "c1");
            expectNewParent("a1", null);
            expectedFlatOrder("a", "a2", "b", "c", "c1", "a1");
        }

        @Test
        void lastBranchMovedFirstAndBackToBottom() {
            startWithTree("a", "a1", "b", "c", "c1", "c1x");
            moveByUser("c", "a");
            expectedFlatOrder("c", "c1", "c1x", "a", "a1", "b");
            moveByUser("c", "b");
            expectedFlatOrder("a", "a1", "b", "c", "c1", "c1x");
        }

        @Test
        void parentWithCollapsedChildMovedDown() {
            startWithTree("a", "a1", "a1x", "a2", "b", "c");
            grid.collapse(steps.get("a1"));
            expectedFlatOrder("a", "a1", "a2", "b", "c");
            moveByUser("a", "b");
            expectedFlatOrder("b", "a", "a1", "a2", "c");
        }

        @Test
        void parentWithCollapsedChildMovedUp() {
            startWithTree("a", "b", "b1", "b1x", "b2", "c");
            grid.collapse(steps.get("b1"));
            moveByUser("b", "a");
            expectedFlatOrder("b", "b1", "b2", "a", "c");
        }

        @Test
        void parentWithCollapsedChildMovedWithClientDecidedParent() {
            startWithTree("a", "a1", "a1x", "a2", "b", "c");
            grid.collapse(steps.get("a1"));
            moveByUser("a", "c", null);
            expectedFlatOrder("b", "c", "a", "a1", "a2");
        }

        @Test
        void parentWithCollapsedChildKeepsChildCollapsedAfterMove() {
            startWithTree("a", "a1", "a1x", "a2", "b");
            grid.collapse(steps.get("a1"));
            moveByUser("a", "b");
            assertFalse(grid.isExpanded(steps.get("a1")));
            tester.expand(2);
            expectedFlatOrder("b", "a", "a1", "a1x", "a2");
        }

        // parent decided by the client (live row reordering)

        @Test
        void clientDecidedParentMakesRootFirstChild() {
            startWithTree("a", "a1", "a2", "b", "c");
            moveByUser("b", "a1", "a");
            expectNewParent("b", "a");
            expectedFlatOrder("a", "b", "a1", "a2", "c");
        }

        @Test
        void clientDecidedParentMakesStepLastChild() {
            startWithTree("a", "a1", "a2", "b", "c");
            moveByUser("c", "b", "a");
            expectNewParent("c", "a");
            expectedFlatOrder("a", "a1", "a2", "c", "b");
        }

        @Test
        void clientDecidedRootMovesBranchOutOfParent() {
            startWithTree("a", "a1", "a1x", "b", "c", "c1");
            moveByUser("a1", "c1", null);
            expectNewParent("a1", null);
            expectedFlatOrder("a", "b", "c", "c1", "a1", "a1x");
        }

        @Test
        void clientDecidedParentKeepsParentAmongSiblings() {
            startWithTree("a", "a1", "a2", "a3", "b");
            moveByUser("a3", "a1", "a");
            expectedFlatOrder("a", "a3", "a1", "a2", "b");
        }

        @Test
        void clientDecidedParentInOwnSubTreeFallsBackToRules() {
            startWithTree("a", "a1", "a2", "b", "c");
            moveByUser("a", "b", "a1");
            expectedFlatOrder("b", "a", "a1", "a2", "c");
        }

        @Test
        void moveIntoOwnSubTreeIsReset() {
            startWithTree("a", "a1", "a2", "b", "c");
            moveByUser("a", "a2");
            expectedFlatOrder("a", "a1", "a2", "b", "c");
        }
    }
}
