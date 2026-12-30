# Gantt Flow addon

Gantt chart component for Vaadin Flow (Vaadin 25). Steps and sub-steps are shown on a timeline with hour, day, week, month or year resolution. Users can move and resize steps with mouse, touch or keyboard, and the Java API adds, moves, updates and removes them. An optional caption `Grid` or `TreeGrid` can be kept in sync with the steps.

Multi-module Maven project:

- `gantt-flow-addon`: the add-on sources, built into the JAR deliverable.
- `gantt-flow-demo`: demo application, built into a WAR package.
- `gantt-flow-it`: browser integration tests (Playwright) with a small test application.

# Demo

https://gantt-flow.onrender.com/

# Example

```java
Gantt gantt = new Gantt();
gantt.setWidth("100%");
gantt.setResolution(Resolution.Day);
gantt.setStartDate(LocalDate.now());
gantt.setEndDate(LocalDate.now().plusMonths(2));

Step step = new Step();
step.setCaption("First Step");
step.setBackgroundColor("#9cfb84");
step.setStartDate(LocalDate.now().atTime(12, 0));
step.setEndDate(step.getStartDate().plusWeeks(1));
gantt.addStep(step);

SubStep subStep = new SubStep(step);
subStep.setCaption("Part 1");
subStep.setStartDate(step.getStartDate());
subStep.setEndDate(step.getStartDate().plusDays(3));
gantt.addSubStep(subStep);
```

# API

The main classes are in `org.vaadin.tltv.gantt`:

| Class | Description |
| --- | --- |
| `Gantt` | The component. Timeline settings, step operations, events and the caption grid. |
| `model.Step` | A step on its own row. |
| `model.SubStep` | A step inside a `Step` row. Created with its owner: `new SubStep(owner)`. |
| `model.GanttStep` | Common base class of `Step` and `SubStep`. |
| `model.Resolution` | Timeline resolution: `Hour`, `Day`, `Week`, `Month`, `Year`. |
| `model.VisibleRange` | Start and end of the timeline part currently visible. |
| `model.KeyboardAction` | Actions of the keyboard navigation, for changing their keys. |
| `model.GanttTarget` | Row, step and date where a context menu was opened. |
| `element.StepElement` | Server-side element of a rendered step. Tooltips, context menus and custom content. |
| `event.*` | Click, move, resize and data change events. |

## Timeline

| Method | Description | Default |
| --- | --- | --- |
| `setResolution(Resolution)` | Timeline resolution. | `Day` |
| `setStartDate(LocalDate)` / `setEndDate(LocalDate)` | Inclusive date range. Use with `Day`, `Week`, `Month` and `Year`. | today, today + 1 month |
| `setStartDateTime(LocalDateTime)` / `setEndDateTime(LocalDateTime)` | Inclusive date and time range. Use with `Hour`. | |
| `setLocale(Locale)` | Language of month and weekday names, and the first day of the week. | UI locale |
| `setTimeZone(TimeZone)` | Time zone of the timeline. | `Europe/London` |
| `setTwelveHourClock(boolean)` | 12-hour time format in the timeline. | `false` |
| `setYearRowVisible(boolean)` / `setMonthRowVisible(boolean)` | Show the year and month header rows. | `true` |
| `setCurrentTimeVisible(boolean)` | Highlight the current date and draw a line at the current time. | `false` |
| `setHierarchyLinesVisible(boolean)` | Show the tree of steps (see [Step hierarchy](#step-hierarchy)) with lines from each parent step to its child rows right below it. A dot marks where a line enters a step when the step above covers it. | `false` |
| `setWidth(String)` / `setHeight(String)` | Component size. With a fixed height the content scrolls vertically. | `100%` / `auto` |
| `fetchVisibleRange(SerializableConsumer<VisibleRange>)` | Reads the visible part of the timeline from the browser, asynchronously. Gives `null` if the timeline isn't rendered yet. | |

```java
gantt.setResolution(Resolution.Month);
gantt.setStartDate(LocalDate.of(2026, 1, 1));
gantt.setEndDate(LocalDate.of(2027, 12, 31));

gantt.setResolution(Resolution.Hour);
gantt.setStartDateTime(LocalDateTime.of(2026, 12, 10, 8, 0));
gantt.setEndDateTime(LocalDateTime.of(2026, 12, 12, 18, 0));
```

## User interaction

| Method | Description | Default |
| --- | --- | --- |
| `setMovableSteps(boolean)` | Users can move steps. | `true` |
| `setResizableSteps(boolean)` | Users can resize steps. | `true` |
| `setMovableStepsBetweenRows(boolean)` | Users can move steps to another row. Has no effect when steps aren't movable. | `true` |
| `setSnapToResolution(boolean)` | Moved and resized steps snap to the start of the nearest hour, day, week or month, depending on the resolution. | `false` |
| `setLiveRowReordering(boolean)` | While a step is dragged to another row, the other rows make room for it, showing the order after the drop. The step's new parent is shown while dragging. | `false` |
| `setSnapOffset(Duration)` | Shifts the snapping points, e.g. `Duration.ofHours(8)` snaps to 08:00 in the day resolution. | none |
| `setSnapFunction(String)` | Custom snapping as the body of a JavaScript function with arguments `date` and `context`, returning the snapped `Date`. `context.snap(date)` is the default snapping. | none |
| `setSnapJsFunction(JsFunction)` | Same as above, with values from the server as captures `$0`, `$1`, ... | none |
| `setStepCaptionOverflow(boolean)` | A caption that doesn't fit in its step may run past the step's end, up to `--gantt-step-caption-overflow-width`. Steps with sub-steps are not affected. | `true` |
| `setKeyboardNavigation(boolean)` | Users can focus rows and steps, and move and resize steps, with the keyboard. See [Keyboard navigation](#keyboard-navigation). | `false` |
| `setExtendOwnerStepOnly(boolean)` | When a sub-step moves, only extend its owner step's dates and never shrink them. When `false`, the owner's dates fit its sub-steps. | `false` |

## Keyboard navigation

Turn on with `setKeyboardNavigation(true)`. The Gantt is then one tab stop. `Enter` goes from the content to a row, a step and the step's move mode, and `Backspace` goes back. Moves, resizes and clicks fire the same events as with the mouse.

Change the keys if they conflict with the application's:

```java
gantt.setKeyboardNavigation(true);
gantt.setKeys(KeyboardAction.STEP_ENTER, "Ctrl+Shift+Enter"); // instead of Enter
gantt.setKeys(KeyboardAction.STEP_CLICK, "Space", "F2"); // alternatives
gantt.setKeys(KeyboardAction.STEP_LEAVE); // disabled
gantt.resetKeys(KeyboardAction.STEP_ENTER); // back to the default, resetKeys() for all
```

A key is a character or a [key name](https://developer.mozilla.org/docs/Web/API/UI_Events/Keyboard_event_key_values) such as `Enter` or `F2`, `Space` for the space bar and `Plus` for `+`, with any of `Ctrl`, `Shift`, `Alt` and `Meta` (Cmd on macOS) before it. `getKeys(KeyboardAction)` returns the current keys.

| `KeyboardAction` | Default keys | Description |
| --- | --- | --- |
| `CONTENT_ENTER` | `Enter` | Focus the first visible row. |
| `CONTENT_CLICK` | `Space` | Fire a `GanttClickEvent` without a row. |
| `CONTENT_LEAVE` | `Escape` | Leave the Gantt. |
| `ROW_UP` | `ArrowUp` | Focus the previous row. |
| `ROW_DOWN` | `ArrowDown` | Focus the next row. |
| `ROW_LEFT` | `ArrowLeft` | Scroll left. |
| `ROW_RIGHT` | `ArrowRight` | Scroll right. |
| `ROW_ENTER` | `Enter` | Focus the row's step. |
| `ROW_CLICK` | `Space` | Fire a `GanttClickEvent` for the row. |
| `ROW_BACK` | `Backspace`, `Escape` | Focus the content. |
| `STEP_UP` | `ArrowUp` | Focus the step of the previous row. |
| `STEP_DOWN` | `ArrowDown` | Focus the step of the next row. |
| `STEP_LEFT` | `ArrowLeft` | Focus the previous step or sub-step in the row. |
| `STEP_RIGHT` | `ArrowRight` | Focus the next step or sub-step in the row. |
| `STEP_ENTER` | `Enter` | Start move mode, if the step can be moved or resized. |
| `STEP_CLICK` | `Space` | Fire a `StepClickEvent`. |
| `STEP_BACK` | `Backspace` | Focus the row. |
| `STEP_LEAVE` | `Escape` | Focus the content. |
| `MOVE_UP` | `ArrowUp` | Move to the previous row. |
| `MOVE_DOWN` | `ArrowDown` | Move to the next row. |
| `MOVE_LEFT` | `ArrowLeft` | Move earlier. |
| `MOVE_RIGHT` | `ArrowRight` | Move later. |
| `MOVE_START_LEFT` | `Shift+ArrowLeft` | Move the start earlier. |
| `MOVE_START_RIGHT` | `Shift+ArrowRight` | Move the start later. |
| `MOVE_END_LEFT` | `Ctrl+ArrowLeft`, `Meta+ArrowLeft` | Move the end earlier. |
| `MOVE_END_RIGHT` | `Ctrl+ArrowRight`, `Meta+ArrowRight` | Move the end later. |
| `MOVE_ACCEPT` | `Enter` | Accept the new position. Fires a `StepMoveEvent`, a `StepResizeEvent` or both. |
| `MOVE_CANCEL` | `Escape` | Cancel the move. |

## Steps

Every step has a UID. It's generated when the step is added, if not set before. Methods that take a UID or a `GanttStep` work with both steps and sub-steps.

`GanttStep` properties: `caption`, `backgroundColor` (e.g. `#a8d9ff` or `red`), `startDate` and `endDate` (inclusive `LocalDateTime`), `movable` and `resizable` (whether users can move or resize this step, `true` by default), `uid` and `identifier` (an optional application-specific `Long`).

| Method | Description |
| --- | --- |
| `addStep(Step)`, `addSteps(...)` | Append steps. `addSteps` takes a `Collection`, varargs or a `Stream`. |
| `addStep(int, Step)` | Insert a step at the index. An existing step is moved there. |
| `addSubStep(SubStep)` | Append a sub-step to its owner step. |
| `moveStep(int, Step)`, `moveSubStep(int, SubStep)`, `moveStep(int, GanttStep)` | Move a step to the index, or a sub-step to the step at the index. |
| `removeStep(Step)`, `removeSteps(...)`, `removeAnyStep(String uid)`, `removeAnyStep(GanttStep)` | Remove steps or sub-steps. |
| `refresh(String uid)` | Update the rendered step after changing its model. |
| `updateOwnerDatesBySubStep(SubStep)` | Update and refresh the owner step after its sub-step changed. |
| `updateSubStepsByMovedOwner(String uid, LocalDateTime previousStart)` | Shift sub-steps by the amount their owner moved. |
| `getSteps()`, `getStepsList()`, `getSubSteps()`, `getFlatSteps()` | Steps, sub-steps, or both in row order. |
| `getStep(uid)`, `getSubStep(uid)`, `getAnyStep(uid)` | Find a step by UID. |
| `contains(...)`, `indexOf(...)` | Check if a step exists and get its row index. |
| `getStepElement(uid)`, `getStepElements()`, `getSubStepElements(uid)`, `getFlatStepElements()` | Rendered `StepElement`s. |

Change a step's properties and refresh it:

```java
step.setCaption("Renamed");
step.setEndDate(step.getEndDate().plusDays(2));
gantt.refresh(step.getUid());
```

## Step elements

`StepElement` is the rendered step. Use it to add tooltips, context menus and custom content:

```java
StepElement element = gantt.getStepElement(step.getUid());

element.addTooltip(step.getCaption());

element.addContextMenu((contextMenu, uid) -> {
    contextMenu.removeAll();
    contextMenu.addItem("Remove", e -> gantt.removeAnyStep(uid));
});

ProgressBar progress = new ProgressBar(0, 100, 30);
element.add(progress); // placed in the step's "step-content" slot
```

## Context menu

`addContextMenu` adds a menu for the background and the steps, opened with the secondary mouse button or a long touch. The builder gets the target where the menu was opened:

```java
gantt.addContextMenu((contextMenu, target) -> {
    contextMenu.removeAll();
    Step step = gantt.getStep(target.rowUid());
    if (step != null) {
        contextMenu.addItem("Remove " + step.getCaption(), e -> gantt.removeStep(step));
    }
});
```

`GanttTarget` has the row's `index()` and `rowUid()` (`null` below the rows), `uid()` of the step or sub-step (`null` on the background) and `date()`. A step or sub-step with a context menu of its own opens that instead. Don't use click events for the target: a long touch doesn't fire them.

## Events

| Listener | Event | Fired when |
| --- | --- | --- |
| `addGanttClickListener` | `GanttClickEvent` | The background is clicked. `getIndex()` row index and `getRowUid()` UID of the row's step (`null` below the rows), `getDate()` clicked date and time, `getButton()` mouse button (`null` with the keyboard). |
| `addStepClickListener` | `StepClickEvent` | A step is clicked. `getAnyStep()`, `getIndex()`, `getDate()` clicked date and time. |
| `addStepMoveListener` | `StepMoveEvent` | A user moved a step. `getAnyStep()`, `getStart()`, `getEnd()`, `getNewUid()` (step of the target row). |
| `addStepResizeListener` | `StepResizeEvent` | A user resized a step. `getAnyStep()`, `getStart()`, `getEnd()`. |
| `addDataChangeListener` | `GanttDataChangeEvent` | Steps were added, removed or moved. `getDataEvent()` is `STEP_ADD`, `STEP_REMOVE` or `STEP_MOVE`, `getSteps()` the changed steps. |

A move is applied to the model before move listeners are called. A resize isn't, so update the model in the resize listener:

```java
gantt.addStepResizeListener(event -> {
    GanttStep resized = event.getAnyStep();
    resized.setStartDate(event.getStart());
    resized.setEndDate(event.getEnd());
    if (resized.isSubstep()) {
        gantt.updateOwnerDatesBySubStep((SubStep) resized);
    } else {
        gantt.refresh(resized.getUid());
    }
});
```

## Step hierarchy

Steps can form a tree. `Step.getParent()` returns a step's parent, or `null` for a top-level step. Without a caption `TreeGrid`, the parent is set with `Step.setParent(Step)`. Put child steps right after their parent:

```java
child.setParent(parentStep);
gantt.addSteps(parentStep, child);
```

Call `gantt.refresh(uid)` after changing the parent of a step already in the Gantt. When a caption `TreeGrid` is used, its `TreeData` decides the parents: `buildCaptionTreeGrid` builds its tree from the parents that are set, and the Gantt then keeps `Step.getParent()` in sync with the tree data. Change the hierarchy in the `TreeData` then, not with `setParent`.

A step dragged to another row takes its child rows along. With `setLiveRowReordering(true)`, the step's new parent is decided by the rows around it after the drop: the parent's row is highlighted while dragging, and a small label next to the step shows `↳` (child of the highlighted row) or `⇤` (top level).

## Caption grid

`buildCaptionGrid(String header)` creates a `Grid<Step>` with one caption column, kept in sync with the steps and scrolled together with the Gantt. `buildCaptionTreeGrid(String header)` creates a `TreeGrid<Step>`: expanding a row adds its children as steps and collapsing removes them. The grid isn't attached to any layout, so place it next to the Gantt:

```java
Grid<Step> grid = gantt.buildCaptionGrid("Steps");
grid.setWidth("30%");
grid.setAllRowsVisible(true);

Div wrapper = new Div(grid, gantt);
wrapper.getStyle().set("display", "flex");
```

| Method | Description |
| --- | --- |
| `getCaptionGrid()` / `getCaptionTreeGrid()` | The current caption grid, or `null`. |
| `removeCaptionGrid()` | Stop syncing the caption grid. Doesn't detach it. Steps of a tree grid become a flat list. |
| `expand(Step)`, `expand(Collection<Step>)`, with optional `expandWholeSubTree` | Add the children of the given steps from the tree grid's data. |

A step dragged to another row takes its expanded child rows along, and the tree grid follows the new order and parent after the drop. The tree grid rows don't move while dragging.

Add child steps to a tree grid through its `TreeData`; set their UIDs first:

```java
TreeGrid<Step> treeGrid = gantt.buildCaptionTreeGrid("Steps");
child.setUid(UUID.randomUUID().toString());
treeGrid.getTreeData().addItem(parentStep, child);
```

# Styling

The component renders `<gantt-element>` with `<gantt-step-element>` children, and the timeline header is a `<timeline-element>` inside it. Style them with CSS custom properties in your theme or global stylesheet. The caption grid works with both the Lumo and Aura themes.

```css
gantt-element {
    --grid-line-color: var(--vaadin-border-color-secondary);
    --timeline-col-weekend: #e0e0e0;
    --gantt-step-caption-overflow-width: 12em;
}
```

## Gantt

| Property | Description | Default |
| --- | --- | --- |
| `--grid-line-color` | Background grid lines. | `#eee` |
| `--gantt-current-time-color` | Current time line, see `setCurrentTimeVisible`. | `#e53935` |
| `--gantt-hierarchy-line-color` | Lines from parent steps to their child rows, see `setHierarchyLinesVisible`. Dots take the color of their line. | `#8c8c8c` |
| `--gantt-hierarchy-line-color-2` ... `-5` | Lines moved next to another line in the same column, to tell them apart. Each move takes the next color, after the fifth the first one again. | `#d96f1e`, `#2f86d6`, `#4c9f38`, `#9a6ad6` |
| `--gantt-hierarchy-line-width` | Width of the hierarchy lines. | `1px` |
| `--gantt-new-parent-color` | With `setLiveRowReordering`, the new parent's row while a step is dragged. | `rgba(25, 118, 210, 0.22)` |
| `--gantt-new-parent-range-color` | The rows from the new parent to the end of the dragged branch. | `rgba(25, 118, 210, 0.07)` |
| `--gantt-new-parent-label-color` | Background of the label next to the dragged step: `↳` child of the highlighted row, `⇤` top level. | `#1976d2` |
| `--gantt-new-parent-label-symbol-color` | Symbol in that label. | `#fff` |
| `--gantt-moving-branch-color` | Outline of a dragged step and its child rows. | `#1976d2` |
| `--gantt-moving-branch-shadow` | Shadow of that outline, `none` for no shadow. | `0 2px 8px rgba(0, 0, 0, 0.2)` |
| `--gantt-focus-color` | Outline of the content, row or step focused with the keyboard. | `#1976d2` |
| `--gantt-focused-row-color` | Background of the focused row. | `rgba(25, 118, 210, 0.08)` |
| `--gantt-step-caption-overflow-width` | How far a caption may run past its step's end, see `setStepCaptionOverflow`. | `8em` |
| `--gantt-element-width` / `--gantt-element-height` | Size. Set by `setWidth`/`setHeight`. | `100%` / `auto` |

## Timeline

| Property | Description | Default |
| --- | --- | --- |
| `--timeline-row-background` | Background of the header rows (year, month, day). | `#d0d0d0` |
| `--timeline-row-even-background` | Background of every even month and day block in the header. | `#ddd` |
| `--timeline-row-height` | Height of a header row. | `15px` |
| `--timeline-row-font-size` | Font size of a header row. | `10px` |
| `--timeline-col-background-color` | Background of resolution blocks. | `#ddd` |
| `--timeline-col-even-background-color` | Background of even resolution blocks. | `#ccc` |
| `--timeline-col-weekend` | Background of weekend blocks. | `#ccc` |
| `--timeline-col-font-size` | Font size of resolution blocks. | `10px` |
| `--timeline-col-current` | Background of the current date highlight. | `#ffe082` |
| `--timeline-col-current-color` | Text color of the current date highlight. | `inherit` |
| `--timeline-border-color` | Borders between header and resolution blocks. | `#a9a9a9` |
| `--timeline-col-min-width` | Minimum width of a day or hour block. | width of "MM" |
| `--timeline-col-week-min-width` | Minimum width of a week block. | 4px per day |
| `--timeline-col-month-min-width` | Minimum width of a 30-day month block. | 4px per day |
| `--timeline-col-year-min-width` | Minimum width of a 365-day year block. | 1px per day |

## Steps

A step's color comes from `Step#setBackgroundColor`, which also accepts CSS variables, e.g. `var(--my-step-color)`. Steps can be styled further with these selectors:

| Selector | Matches |
| --- | --- |
| `gantt-step-element` | Any step or sub-step. |
| `gantt-element > gantt-step-element` | Steps, not sub-steps. |
| `gantt-step-element gantt-step-element` | Sub-steps. |
| `gantt-step-element.has-sub-steps` | Steps that have sub-steps. |
| `gantt-step-element[moving]`, `gantt-step-element[resizing]` | Step being moved or resized. |
| `gantt-step-element::part(step-label)` | The caption. |

Steps are 30px tall. To add space between rows, give steps a vertical margin:

```css
gantt-element > gantt-step-element {
    margin-top: 5px;
    margin-bottom: 5px;
}

gantt-step-element::part(step-label) {
    font-weight: 600;
}
```

## Caption grid

The caption grid has the `gantt-caption-grid` class name. Its header height follows the timeline. Its row height is set with `--gantt-caption-grid-row-height` (default `30px`) and should match the Gantt row height, i.e. step height plus vertical margins:

```java
grid.getStyle().set("--gantt-caption-grid-row-height", "40px"); // 30px step + 2 * 5px margin
```

# Dependencies

Main component class `org.vaadin.tltv.gantt.Gantt` is a Java wrapper for the `tltv-gantt-element` web component. This requires two dependencies:
- `tltv-gantt-element` (https://github.com/tltv/gantt-element)
- `tltv-timeline-element` (https://github.com/tltv/timeline-element).

Timeline element and gantt element depend on the following libraries:
- Lit (https://lit.dev/)

# Install

Add the dependency from Maven Central:

```xml
<dependency>
    <groupId>io.github.tltv</groupId>
    <artifactId>gantt-flow-addon</artifactId>
    <version>25.3.3</version>
</dependency>
```

Versions up to 25.1.0 are published as `org.vaadin.addons.tltv.gantt:gantt-flow-addon` in the Vaadin Directory Maven repository (https://maven.vaadin.com/vaadin-addons).

Latest version and instructions are available in Vaadin Directory: https://vaadin.com/directory/component/gantt-flow-add-on

## Development instructions

Building the component and demo in development mode:
1. Run `mvn clean install` (add `-DskipITs` to skip the browser tests)

Running the browser tests (Playwright, Chromium) in `gantt-flow-it`:
1. Run `mvn verify -pl gantt-flow-it -am` in the project root. Chromium is downloaded on the first run.
2. Screenshots of failed checks are saved in `gantt-flow-it/target/it-artifacts`.

Starting the gantt-flow-demo server in development mode:
1. `cd gantt-flow-demo`
2. Run `mvn jetty:run`
3. Open http://localhost:8080 in the browser.

Running the demo in Docker from the project root:
1. Build the image: `docker build -f gantt-flow-demo/Dockerfile -t gantt-flow-demo .`
2. Start the container: `docker run --rm -p 10000:10000 gantt-flow-demo`
3. Open http://localhost:10000 in the browser.

Building the component and demo in production mode and running it:
1. Run `mvn package`
2. `cd gantt-flow-demo`
3. Run `mvn jetty:run-war`

Releasing:
1. Set the release version in the poms and README.md and commit, e.g. `mvn versions:set -DnewVersion=25.3.3 -DprocessAllModules=true -DgenerateBackupPoms=false`
2. Push a matching tag, e.g. `git tag -a 25.3.3 -m 25.3.3 && git push --follow-tags`. The Publish workflow builds, tests and publishes `io.github.tltv:gantt-flow-addon` to Maven Central, and Vaadin Directory picks up the new version from there.

## License
MIT - Tomi Virtanen
