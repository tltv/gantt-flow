/*
 * Copyright 2023 Tomi Virtanen
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), 
 * to deal in the Software without restriction, including without limitation the
 * rights to use, copy, modify, merge, publish, distribute, sublicense, 
 * and/or sell copies of the Software, and to permit persons to whom the 
 * Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in 
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR 
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, 
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL 
 * THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER 
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS 
 * IN THE SOFTWARE.
 */

package org.vaadin.tltv.gantt;

import java.text.DateFormatSymbols;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.vaadin.tltv.gantt.element.StepElement;
import org.vaadin.tltv.gantt.event.GanttClickEvent;
import org.vaadin.tltv.gantt.event.GanttDataChangeEvent;
import org.vaadin.tltv.gantt.event.StepClickEvent;
import org.vaadin.tltv.gantt.event.StepMoveEvent;
import org.vaadin.tltv.gantt.event.StepResizeEvent;
import org.vaadin.tltv.gantt.event.GanttDataChangeEvent.DataEvent;
import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.model.GanttTarget;
import org.vaadin.tltv.gantt.model.KeyboardAction;
import org.vaadin.tltv.gantt.model.Resolution;
import org.vaadin.tltv.gantt.model.Step;
import org.vaadin.tltv.gantt.model.SubStep;
import org.vaadin.tltv.gantt.model.VisibleRange;
import org.vaadin.tltv.gantt.util.GanttUtil;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.dependency.CssImport;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.data.provider.hierarchy.HierarchicalDataProvider;
import com.vaadin.flow.data.provider.hierarchy.TreeData;
import com.vaadin.flow.data.provider.hierarchy.TreeDataProvider;
import com.vaadin.flow.data.renderer.LitRenderer;
import com.vaadin.flow.dom.ElementEffect;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.function.SerializableBiConsumer;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.signals.local.ListSignal;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/**
 * Gantt is a component that shows Gantt chart which is by definition
 * a bar chart that illustrates a project schedule. It's a list of steps where
 * individual step can be divided in multiple substeps. Steps are movable and
 * resizable by mouse/touch devices and API gives control to
 * insert/update/remove steps programmatically. Steps are shown on a timeline
 * which has Hour, Day, Week, Month and Year resolutions. Resolution, date range, language
 * and timezone can be changed with the public API.
 * <p>
 * Gantt component uses 'tltv-gantt-element' and 'tltv-timeline-element' web
 * components.
 */
@Tag("gantt-element")
@NpmPackage(value = "tltv-gantt-element", version = "1.1.6")
@NpmPackage(value = "tltv-timeline-element", version = "1.1.5")
@JsModule("tltv-gantt-element")
@JsModule("./gantt-caption-grid.js")
@CssImport("./gantt-grid.css")
@CssImport("./gantt-step-caption.css")
public class Gantt extends Component implements HasSize {

	private static final String STEP_CAPTION_OVERFLOW_ATTRIBUTE = "step-caption-overflow";

	/**
	 * Called by the context menu when it's about to open. Returns the target
	 * without its step element, which can't be sent to the server. The point is in
	 * the detail of Vaadin's own event, and in the event itself for others (see
	 * {@link ContextMenu#setOpenOnClick(boolean)}).
	 */
	private static final String CONTEXT_MENU_DETAIL_JS = """
			this.getContextMenuBeforeOpenDetail = e => {
				const { index = null, rowUid = null, uid = null, date = null } =
					this.getTargetAt(e.detail?.x ?? e.clientX, e.detail?.y ?? e.clientY) ?? {};
				return { index, rowUid, uid, date };
			};""";

	private Grid<Step> captionGrid;
	private Registration captionGridScrollRegistration;
	private Registration captionGridDataChangeListener;
	private Registration captionGridColumnResizeListener;
	private Registration captionTreeGridExpandListener;
	private Registration captionTreeGridCollapseListener;
	private final Set<ComponentEventListener<StepMoveEvent>> moveListeners = new HashSet<>();
	private final StepListSignal<Step> stepsSignal = new StepListSignal<>();
	private final Map<String, ListSignal<SubStep>> subStepsSignals = new HashMap<>();
	private final Map<String, StepElement> preCachedStepElements = new HashMap<>();
	private final Map<String, Registration> stepElementBindings = new HashMap<>();
	/* Only the actions with other than default keys. */
	private final Map<KeyboardAction, List<String>> keys = new EnumMap<>(KeyboardAction.class);
	private boolean extendOwnerStepOnly;
	/* Parent decided by the client for the step being moved by the user (null uid for root), see handleTreeDataMove. */
	private boolean clientDecidedParent;
	private String clientDecidedParentUid;
	private String snapFunction;
	/* Set instead of snapFunction when snapping is set as a JsFunction. */
	private JsFunction snapJsFunction;

	/**
	 * Default constructor with default settings. Sets locale to match
	 * {@link Component#getLocale()}.
	 */
	public Gantt() {
		setupDefaults();
		// a function can't be a synchronized property, so set it again on every attach
		addAttachListener(event -> {
			applySnapFunction();
			getElement().executeJs(CONTEXT_MENU_DETAIL_JS);
		});
		// let server handle DOM updates for moves between rows
		getElement().setProperty("posponedMoveDOMChanges", true);
		addListener(StepMoveEvent.class, event -> {
			// dates and position are synchronized automatically to server side model
			GanttStep movedStep = event.getAnyStep();
			LocalDateTime previousStartDate = movedStep.getStartDate();
			movedStep.setStartDate(event.getStart());
			movedStep.setEndDate(event.getEnd());
			getStepElement(movedStep.getUid()).getElement().executeJs("this.style.pointerEvents = 'auto'");
			clientDecidedParent = event.isNewParentDecided();
			clientDecidedParentUid = event.getNewParentUid();
			try {
				moveStep(indexOf(event.getNewUid()), movedStep, true);
			} finally {
				clientDecidedParent = false;
				clientDecidedParentUid = null;
			}
			if (!movedStep.isSubstep()) {
				// client keeps sub steps in place relative to the moved owner
				updateSubStepsByMovedOwner(movedStep.getUid(), previousStartDate);
			}
			refresh(movedStep.getUid());
			fireMoveListeners(event);
		});
		ElementEffect.bindChildren(getElement(), stepsSignal,
				step -> {
					StepElement stepElement = createStepElement(ensureUID(step.peek()));
					if (!stepElementBindings.containsKey(stepElement.getUid())) {
						var registration = ElementEffect.bindChildren(stepElement.getElement(),
								subStepsSignals.computeIfAbsent(stepElement.getUid(), k -> new ListSignal<>()),
								subStep -> createStepElement(ensureUID(subStep.peek())).getElement());
						stepElementBindings.put(stepElement.getUid(), registration);
					}
					return stepElement.getElement();
				});
	}

	private StepElement createStepElement(GanttStep step) {
		var cached = preCachedStepElements.remove(step.getUid());
		var element = cached != null ? cached : new StepElement(step);
		element.refresh();
		updateParentUid(element);
		return element;
	}

	/**
	 * Sets the parent step's uid, so that the step's child rows are dragged with
	 * it. The parent comes from the caption TreeGrid's hierarchy when it's used,
	 * otherwise from {@link Step#getParent()}. A parent that is not in the Gantt
	 * is left out.
	 */
	private void updateParentUid(StepElement stepElement) {
		if (stepElement.getModel().isSubstep()) {
			return;
		}
		Step parent = getParent((Step) stepElement.getModel());
		stepElement.setParentUid(parent != null && contains(parent) ? parent.getUid() : null);
	}

	private void updateParentUids() {
		var treeGrid = getCaptionTreeGrid();
		if (treeGrid != null) {
			// also the child steps of collapsed rows, which are not in the Gantt
			syncParentsRecursively(treeGrid.getTreeData(), treeGrid.getTreeData().getRootItems(), null, false);
		}
		getStepElements().forEach(this::updateParentUid);
	}

	/*
	 * Sets Step#getParent() by the tree data, or null for all steps when
	 * clearing. Parents are updated before their children, so the old parents of
	 * the ancestors don't fail the cycle check.
	 */
	private void syncParentsRecursively(TreeData<Step> treeData, List<Step> steps, Step parent, boolean clear) {
		for (Step step : steps) {
			step.setParent(parent);
			syncParentsRecursively(treeData, treeData.getChildren(step), clear ? null : step, clear);
		}
	}

	/*
	 * Parent of the step in the caption TreeGrid's hierarchy when it's used,
	 * otherwise Step#getParent().
	 */
	private Step getParent(Step step) {
		var treeGrid = getCaptionTreeGrid();
		if (treeGrid != null) {
			return treeGrid.getTreeData().contains(step) ? treeGrid.getTreeData().getParent(step) : null;
		}
		return step.getParent();
	}

	/**
	 * Setup component with default settings.
	 */
	public void setupDefaults() {
		setResolution(Resolution.Day);
		setLocale(super.getLocale());
		setTimeZone(TimeZone.getTimeZone("Europe/London"));
		setStartDate(LocalDate.now());
		setEndDate(LocalDate.now().plusMonths(1));
	}

	/**
	 * Set new timeline resolution. Allowed resolutions are
	 * {@link Resolution#Hour}, {@link Resolution#Day},
	 * {@link Resolution#Week}, {@link Resolution#Month} and
	 * {@link Resolution#Year}.
	 *
	 * @param resolution {@link Resolution} enum. Not null.
	 */
	public void setResolution(Resolution resolution) {
		getElement().setAttribute("resolution",
				Objects.requireNonNull(resolution, "Setting null Resolution is not allowed").name());
		refreshForHorizontalScrollbar();
	}

	/**
	 * Get current timeline resolution. Default is {@link Resolution#Day}.
	 * 
	 * @return {@link Resolution} enum
	 */
	public Resolution getResolution() {
		return Resolution.valueOf(getElement().getAttribute("resolution"));
	}

	/**
	 * Set {@link Locale}. Setting locate updates locale of the web component by
	 * language tag. It also
	 * updates month names, week day names and first day of week based on the
	 * {@link Locale}.
	 * 
	 * @param locale New {@link Locale}. Should not be null.
	 */
	public void setLocale(Locale locale) {
		getElement().setAttribute("locale",
				Objects.requireNonNull(locale, "Setting null Locale is not allowed").toLanguageTag());
		setupByLocale();
	}

	/**
	 * Return active locale based on the language tag in the web component.
	 * This may not be in sync with the application locale if it's changed with
	 * {@link Gantt#setLocale(Locale)} or if application locale is changed after
	 * constructor is called. Default constructor calls it once with application's
	 * locale read with {@link Component#getLocale()}.
	 * 
	 * @return Active {@link Locale}
	 */
	@Override
	public Locale getLocale() {
		return Locale.forLanguageTag(getElement().getAttribute("locale"));
	}

	/**
	 * Set {@link TimeZone}.
	 * 
	 * @param timeZone New {@link TimeZone}. Should not be null.
	 */
	public void setTimeZone(TimeZone timeZone) {
		getElement().setAttribute("zone",
				Objects.requireNonNull(timeZone, "Setting null TimeZone is not allowed").getID());
	}

	/**
	 * Get currently active {@link TimeZone} based on the zone in the web component.
	 * Default is "Europe/London".
	 * 
	 * @return Active {@link TimeZone}
	 */
	public TimeZone getTimeZone() {
		return TimeZone.getTimeZone(getElement().getAttribute("zone"));
	}

	/**
	 * Set start date of the timeline. Call this only with {@link Resolution#Day},
	 * {@link Resolution#Week}, {@link Resolution#Month} and
	 * {@link Resolution#Year}.
	 * 
	 * @param startDate Inclusive {@link LocaDate}. Not null.
	 */
	public void setStartDate(LocalDate startDate) {
		Objects.requireNonNull(startDate, "Setting null start date is not allowed");
		getElement().setAttribute("start", GanttUtil.formatDate(resetTimeToMin(startDate.atStartOfDay())));
	}

	/**
	 * Set start date and time of the timeline. Call this only with
	 * {@link Resolution#Hour}.
	 * 
	 * @param startDate Inclusive {@link LocaDateTime}. Not null.
	 */
	public void setStartDateTime(LocalDateTime startDateTime) {
		Objects.requireNonNull(startDateTime, "Setting null start date time is not allowed");
		getElement().setAttribute("start", GanttUtil.formatDateHour(resetTimeToMin(startDateTime)));
	}

	/**
	 * Get start date of the timeline based on the web component's <code>start</code>
	 * attribute.
	 * 
	 * @return Inclusive {@link LocaDate}
	 */
	public LocalDate getStartDate() {
		return LocalDate.from(GanttUtil.parse(getElement().getAttribute("start")));
	}
	
	/**
	 * Get start datetime of the timeline based on the web component's
	 * <code>start</code> attribute.
	 * 
	 * @return Inclusive {@link LocaDateTime}
	 */
	public LocalDateTime getStartDateTime() {
		if(getResolution() == Resolution.Hour) {
			return LocalDateTime.from(GanttUtil.parse(getElement().getAttribute("start")));
		}
		return LocalDateTime.of(getStartDate(), LocalTime.MIN);
	}

	/**
	 * Set end date of the timeline. Call this only with {@link Resolution#Day},
	 * {@link Resolution#Week}, {@link Resolution#Month} and
	 * {@link Resolution#Year}.
	 * 
	 * @param endDate Inclusive {@link LocaDate}. Not null.
	 */
	public void setEndDate(LocalDate endDate) {
		Objects.requireNonNull(endDate, "Setting null end date is not allowed");
		getElement().setAttribute("end", GanttUtil.formatDate(resetTimeToMin(endDate.atStartOfDay())));
	}

	/**
	 * Set end date and time of the timeline. Call this only with
	 * {@link Resolution#Hour}.
	 * 
	 * @param endDateTime Inclusive {@link LocaDateTime}. Not null.
	 */
	public void setEndDateTime(LocalDateTime endDateTime) {
		Objects.requireNonNull(endDateTime, "Setting null end date time is not allowed");
		getElement().setAttribute("end", GanttUtil.formatDateHour(resetTimeToMin(endDateTime)));
	}

	/**
	 * Get end date of the timeline based on the web component's <code>end</code>
	 * attribute.
	 * 
	 * @return Inclusive {@link LocaDate}
	 */
	public LocalDate getEndDate() {
		return LocalDate.from(GanttUtil.parse(getElement().getAttribute("end")));
	}
	
	/**
	 * Get end datetime of the timeline based on the web component's
	 * <code>end</code> attribute.
	 * 
	 * @return Inclusive {@link LocaDateTime}
	 */
	public LocalDateTime getEndDateTime() {
		if(getResolution() == Resolution.Hour) {
			return LocalDateTime.from(GanttUtil.parse(getElement().getAttribute("end")));
		}
		return LocalDateTime.of(getEndDate(), LocalTime.MIN);
	}

	/**
	 * Get value of twelve hour clock boolean flag based on the web component's
	 * <code>twelveHourClock</code> attribute. <code>false</code> defaults to 24
	 * hour clock. Affects time formatting in the timeline.
	 * 
	 * @return <code>true</code> when <code>twelveHourClock</code> is enabled and
	 *         false otherwise
	 */
	public boolean isTwelveHourClock() {
		return getElement().getProperty("twelveHourClock", false);
	}

	/**
	 * Set value of twelve hour clock boolean flag to the web component's
	 * <code>twelveHourClock</code> attribute.
	 * 
	 * @param enabled <code>true</code> when <code>twelveHourClock</code> is enabled
	 *                and false otherwise
	 */
	public void setTwelveHourClock(boolean enabled) {
		getElement().setProperty("twelveHourClock", enabled);
	}

	public void setYearRowVisible(boolean visible) {
		getElement().setProperty("yearRowVisible", visible);
		refreshForHorizontalScrollbar();
	}

	/**
	 * Get year row visibility flag for the timeline based on the web component's
	 * <code>yearRowVisible</code> property. Default is <code>true</code>.
	 */
	public boolean isYearRowVisible() {
		return getElement().getProperty("yearRowVisible", true);
	}

	public void setMonthRowVisible(boolean visible) {
		getElement().setProperty("monthRowVisible", visible);
		refreshForHorizontalScrollbar();
	}

	/**
	 * Get month row visibility flag for the timeline based on the web component's
	 * <code>monthRowVisible</code> property. Default is <code>true</code>.
	 */
	public boolean isMonthRowVisible() {
		return getElement().getProperty("monthRowVisible", true);
	}

	/**
	 * Set visibility of the current date and time indicators. When visible, the
	 * current day is highlighted in the timeline and a vertical line is drawn in
	 * the content at the current time. Maps to the web component's
	 * <code>currentTimeVisible</code> property.
	 *
	 * @param visible <code>true</code> to show current date and time indicators
	 */
	public void setCurrentTimeVisible(boolean visible) {
		getElement().setProperty("currentTimeVisible", visible);
	}

	/**
	 * Get current date and time indicator visibility flag based on the web
	 * component's <code>currentTimeVisible</code> property. Default is
	 * <code>false</code>.
	 */
	public boolean isCurrentTimeVisible() {
		return getElement().getProperty("currentTimeVisible", false);
	}

	/**
	 * Set whether lines show the tree of steps (see {@link Step#getParent()}):
	 * lines run from each parent step to its child rows right below it. Maps to the web component's
	 * <code>hierarchyLinesVisible</code> property. Default is <code>false</code>.
	 *
	 * @param visible <code>true</code> to show the hierarchy lines
	 */
	public void setHierarchyLinesVisible(boolean visible) {
		getElement().setProperty("hierarchyLinesVisible", visible);
	}

	/**
	 * Get boolean value of the web component's <code>hierarchyLinesVisible</code>
	 * property. Default is <code>false</code>.
	 */
	public boolean isHierarchyLinesVisible() {
		return getElement().getProperty("hierarchyLinesVisible", false);
	}

	public void setMovableSteps(boolean enabled) {
		getElement().setProperty("movableSteps", enabled);
	}
	
	/**
	 * Get boolean value of the web component's <code>movableSteps</code> attribute.
	 * Attribute controls if steps are movable by user interactions using mouse or
	 * touch device. Default is <code>true</code>.
	 */
	public boolean isMovableSteps() {
		return getElement().getProperty("movableSteps", true); 
	}
	
	public void setResizableSteps(boolean enabled) {
		getElement().setProperty("resizableSteps", enabled);
	}
	
	/**
	 * Get boolean value of the web component's <code>resizableSteps</code> attribute.
	 * Attribute controls if steps are resizable by user interactions using mouse or
	 * touch device. Default is <code>true</code>.
	 */	
	public boolean isResizableSteps() {
		return getElement().getProperty("resizableSteps", true); 
	}
	
	public void setMovableStepsBetweenRows(boolean enabled) {
		getElement().setProperty("movableStepsBetweenRows", enabled);
	}
	
	/**
	 * Get boolean value of the web component's <code>movableStepsBetweenRows</code>
	 * attribute. Attribute controls if steps are movable between rows by user
	 * interactions using mouse or touch device. Default is <code>true</code>. If
	 * {@link #isMovableSteps()} is <code>false</code>, then steps are not movable
	 * between rows either even if set to <code>true</code>.
	 */
	public boolean isMovableStepsBetweenRows() {
		return getElement().getProperty("movableStepsBetweenRows", true); 
	}

	/**
	 * Set whether the other rows make room for a step while it's dragged to
	 * another row, showing the order after the drop. The new parent of the step
	 * (see {@link Step#getParent()}) is then shown while dragging and decided by
	 * the client. Default is <code>false</code>.
	 */
	public void setLiveRowReordering(boolean enabled) {
		getElement().setProperty("liveRowReordering", enabled);
	}

	/**
	 * Get boolean value of the web component's <code>liveRowReordering</code>
	 * property. Default is <code>false</code>.
	 */
	public boolean isLiveRowReordering() {
		return getElement().getProperty("liveRowReordering", false);
	}

	/**
	 * Set whether moved and resized steps snap to the start of the nearest
	 * hour, day, week or month depending on the current resolution. Default is
	 * <code>false</code>.
	 */
	public void setSnapToResolution(boolean enabled) {
		getElement().setProperty("snapToResolution", enabled);
	}

	/**
	 * Get boolean value of the web component's <code>snapToResolution</code>
	 * property. When <code>true</code>, moved and resized steps snap to the start
	 * of the nearest hour, day, week or month depending on the current
	 * resolution. Default is <code>false</code>.
	 */
	public boolean isSnapToResolution() {
		return getElement().getProperty("snapToResolution", false);
	}

	/**
	 * Shift the snapping points of {@link #setSnapToResolution(boolean)} from the
	 * start of each hour, day, week or month by the given wall-clock duration.
	 * For example <code>Duration.ofHours(8)</code> snaps to 08:00 in the day
	 * resolution and <code>Duration.ofDays(-1)</code> to the last day of the
	 * month in the month resolution. <code>null</code> removes the offset.
	 */
	public void setSnapOffset(Duration offset) {
		if (offset == null || offset.isZero()) {
			getElement().removeProperty("snapOffset");
		} else {
			// Duration.toString() puts the sign after "PT" ("PT-8H"), the web component expects "-PT8H"
			getElement().setProperty("snapOffset", (offset.isNegative() ? "-" : "") + offset.abs());
		}
	}

	/**
	 * Get the offset of the snapping points set with
	 * {@link #setSnapOffset(Duration)}. Default is {@link Duration#ZERO}.
	 */
	public Duration getSnapOffset() {
		String offset = getElement().getProperty("snapOffset");
		return offset == null || offset.isEmpty() ? Duration.ZERO : Duration.parse(offset);
	}

	/**
	 * Set custom snapping for {@link #setSnapToResolution(boolean)} as the body
	 * of a JavaScript function. It runs in the browser while a step is moved or
	 * resized, with arguments <code>date</code> (the <code>Date</code> under the
	 * pointer) and <code>context</code>, and returns the <code>Date</code> the step
	 * edge snaps to. <code>context</code> has <code>resolution</code>,
	 * <code>zone</code>, <code>firstDayOfWeek</code>, <code>edge</code>
	 * (<code>'start'</code> or <code>'end'</code>) and <code>snap(date)</code>, the
	 * default snapping. For example, to snap only the start of a step and leave
	 * the end where it's dropped:
	 * 
	 * <pre>
	 * gantt.setSnapFunction("return context.edge === 'start' ? context.snap(date) : date;");
	 * </pre>
	 * 
	 * The code is run as is, so never build it from user input. To use values from
	 * the server, see {@link #setSnapJsFunction(JsFunction)}. <code>null</code>
	 * restores the default snapping.
	 */
	public void setSnapFunction(String functionBody) {
		this.snapFunction = functionBody == null || functionBody.isBlank() ? null : functionBody;
		this.snapJsFunction = null;
		if (isAttached()) {
			applySnapFunction();
		}
	}

	/**
	 * Set custom snapping like {@link #setSnapFunction(String)}, with values from
	 * the server as captures <code>$0</code>, <code>$1</code>, ... of the function.
	 * The arguments are named <code>date</code> and <code>context</code>, unless
	 * the function has names of its own. For example, to snap to 15 minutes:
	 * 
	 * <pre>
	 * gantt.setSnapJsFunction(JsFunction.of("return new Date(Math.round(date.getTime() / $0) * $0);",
	 * 		Duration.ofMinutes(15).toMillis()));
	 * </pre>
	 * 
	 * <code>null</code> restores the default snapping.
	 */
	public void setSnapJsFunction(JsFunction function) {
		this.snapFunction = null;
		this.snapJsFunction = function == null || !function.getArgumentNames().isEmpty() ? function
				: function.withArguments("date", "context");
		if (isAttached()) {
			applySnapFunction();
		}
	}

	/**
	 * Get the body of the custom snapping function set with
	 * {@link #setSnapFunction(String)} or {@link #setSnapJsFunction(JsFunction)}, or <code>null</code> for the default
	 * snapping.
	 */
	public String getSnapFunction() {
		return snapJsFunction != null ? snapJsFunction.getBody() : snapFunction;
	}

	private void applySnapFunction() {
		if (snapJsFunction != null) {
			getElement().executeJs("this.snapFunction = $0;", snapJsFunction);
			return;
		}
		getElement().executeJs("this.snapFunction = $0 ? new Function('date', 'context', $0) : undefined;",
				snapFunction);
	}

	/**
	 * Set whether rows and steps can be focused, and steps moved and resized, with
	 * the keyboard. Keys can be changed with
	 * {@link #setKeys(KeyboardAction, String...)}. Default is <code>false</code>.
	 *
	 * @param enabled <code>true</code> to enable keyboard navigation
	 */
	public void setKeyboardNavigation(boolean enabled) {
		getElement().setProperty("keyboardNavigation", enabled);
	}

	/**
	 * Get boolean value of the web component's <code>keyboardNavigation</code>
	 * property. Default is <code>false</code>.
	 */
	public boolean isKeyboardNavigation() {
		return getElement().getProperty("keyboardNavigation", false);
	}

	/**
	 * Set the keys of a keyboard navigation action, replacing its current keys.
	 * Several keys are alternatives, and no keys disables the action:
	 *
	 * <pre>
	 * gantt.setKeys(KeyboardAction.STEP_ENTER, "Ctrl+Shift+Enter");
	 * gantt.setKeys(KeyboardAction.STEP_CLICK, "Space", "F2");
	 * gantt.setKeys(KeyboardAction.STEP_LEAVE); // disabled
	 * </pre>
	 *
	 * A key is a character or a browser's key name, such as <code>Enter</code>,
	 * <code>F2</code> or <code>PageUp</code>, <code>Space</code> for the space bar
	 * or <code>Plus</code> for <code>+</code>. It can be preceded by any of
	 * <code>Ctrl</code>, <code>Shift</code>, <code>Alt</code> and <code>Meta</code>
	 * (Cmd on macOS), which have to match exactly. Case doesn't matter. The browser
	 * ignores unknown keys, with a warning in its console for a malformed one.
	 * <p>
	 * A key set here is taken from the action that has it by default when the same
	 * thing is focused.
	 *
	 * @param action the action. Not null.
	 * @param keys   key combinations, not null or blank
	 * @see #resetKeys(KeyboardAction)
	 */
	public void setKeys(KeyboardAction action, String... keys) {
		Objects.requireNonNull(action, "action must not be null");
		List<String> newKeys = List.of(keys);
		if (newKeys.stream().anyMatch(String::isBlank)) {
			throw new IllegalArgumentException("Key must not be blank, use \"Space\" for the space bar");
		}
		this.keys.put(action, newKeys);
		updateKeyBindings();
	}

	/**
	 * Get the keys of a keyboard navigation action: the ones set with
	 * {@link #setKeys(KeyboardAction, String...)}, or the default keys. Empty when
	 * the action is disabled.
	 */
	public List<String> getKeys(KeyboardAction action) {
		return keys.getOrDefault(action, action.getDefaultKeys());
	}

	/** Restore the default keys of a keyboard navigation action. */
	public void resetKeys(KeyboardAction action) {
		keys.remove(action);
		updateKeyBindings();
	}

	/** Restore the default keys of all keyboard navigation actions. */
	public void resetKeys() {
		keys.clear();
		updateKeyBindings();
	}

	private void updateKeyBindings() {
		ObjectNode bindings = JsonNodeFactory.instance.objectNode();
		keys.forEach((action, actionKeys) -> {
			var array = bindings.withObjectProperty(action.getLevel()).putArray(action.getAction());
			actionKeys.forEach(array::add);
		});
		getElement().setPropertyJson("keyBindings", bindings);
	}

	/**
	 * Set whether a step caption that doesn't fit in its step may overflow past
	 * the step's end. The overflow is limited by the
	 * <code>--gantt-step-caption-overflow-width</code> CSS custom property
	 * (default <code>8em</code>), after which the caption is truncated. The
	 * overflowing caption ignores pointer events, so clicks and touches on it
	 * reach the step inside its bounds and the background outside them. Steps
	 * with sub-steps are not affected. Default is <code>true</code>.
	 *
	 * @param enabled <code>true</code> to let captions overflow, <code>false</code>
	 *                to truncate them at the step's end
	 */
	public void setStepCaptionOverflow(boolean enabled) {
		if (enabled) {
			getElement().removeAttribute(STEP_CAPTION_OVERFLOW_ATTRIBUTE);
		} else {
			getElement().setAttribute(STEP_CAPTION_OVERFLOW_ATTRIBUTE, "false");
		}
	}

	/**
	 * Get whether a step caption that doesn't fit in its step may overflow past
	 * the step's end. Default is <code>true</code>.
	 *
	 * @see #setStepCaptionOverflow(boolean)
	 */
	public boolean isStepCaptionOverflow() {
		return !"false".equals(getElement().getAttribute(STEP_CAPTION_OVERFLOW_ATTRIBUTE));
	}

	/**
	 * Fetch the part of the timeline currently visible in the content, e.g. to
	 * place a new step where the user can see it. The range is read from the
	 * browser, so the callback is called asynchronously. It receives
	 * <code>null</code> if the timeline is not rendered yet.
	 *
	 * @param callback receives the visible range or <code>null</code>. Not null.
	 */
	public void fetchVisibleRange(SerializableConsumer<VisibleRange> callback) {
		Objects.requireNonNull(callback, "callback must not be null");
		getElement().executeJs("return this.getVisibleRange();")
				.then(result -> callback.accept(toVisibleRange(result)));
	}

	static VisibleRange toVisibleRange(JsonNode result) {
		if (result == null || !result.isObject()) {
			return null;
		}
		return new VisibleRange(GanttUtil.parseLocalDateTime(result.get("start").asString()),
				GanttUtil.parseLocalDateTime(result.get("end").asString()));
	}
	
	/**
	 * Add new step components based on the given collection of step descriptors.
	 * New components are appended at the end.
	 * 
	 * @param steps a collection of step descriptor objects for the new components.
	 */
	public void addSteps(Collection<Step> steps) {
		if(steps != null) {
			addSteps(steps.stream());
		}
	}
	
	/**
	 * Add new step components based on the given varargs of step descriptors. New
	 * components are appended at the end.
	 * 
	 * @param steps a varargs of step descriptor objects for the new components.
	 */
	public void addSteps(Step... steps) {
		if(steps != null) {
			addSteps(Stream.of(steps));
		}
	}
	
	/**
	 * Add new step components based on the given stream of step descriptors. New
	 * components are appended at the end.
	 * 
	 * @param steps a stream of step descriptor objects for the new components.
	 */
	public void addSteps(Stream<Step> steps) {
		if(steps == null) {
			return;
		}
		var list = steps.toList();
		list.forEach(this::appendStep);
		fireDataChangeEvent(DataEvent.STEP_ADD, list.stream());
	}
	
	/**
	 * Add new step component based on the given step descriptor. New component is
	 * appended at the end.
	 * 
	 * @param step a step descriptor object for the new component
	 */
	public void addStep(Step step) {
		appendStep(step);
		fireDataChangeEvent(DataEvent.STEP_ADD, Stream.of(step));
	}

	/**
	 * Add new sub step component based on the given sub step descriptor. New
	 * components are appended at the end of the owner step component layout.
	 * 
	 * @param subStep a sub step descriptor object for the new component
	 */
	public void addSubStep(SubStep subStep) {
		var subListSignal = subStepsSignals.computeIfAbsent(subStep.getOwner().getUid(), k -> new ListSignal<>());
		subListSignal.insertLast(ensureUID(subStep));
	}

	private void addSubStepElement(StepElement subStepElement) {
		StepElement ownerStepElement = getStepElements().collect(Collectors.toList())
				.get(indexOf(((SubStep) subStepElement.getModel()).getOwner().getUid()));
		ownerStepElement.getElement().appendChild(subStepElement.getElement());
	}
	
	/**
	 * Add step component based on the given step descriptor. New component is moved
	 * to the given index, moving previous component one index forward. If step
	 * already exists based on its UID, then it will be moved. See
	 * {@link #moveStep(int, GanttStep)}.
	 * 
	 * @param index zero based index for new position
	 * @param step  a step descriptor object for the new or existing component
	 */
	public void addStep(int index, Step step) {
		addStep(index, step, true);
	}

	private void addStep(int index, Step step, boolean fireDataEvent) {
        if (contains(ensureUID(step))) {
            moveStep(index, step);
        } else {
			stepsSignal.insertAt(index, step);
			if (fireDataEvent) {
				fireDataChangeEvent(DataEvent.STEP_ADD, Stream.of(step));
			}
        }
    }

	/**
	 * Moves given step or sub step. Same as {@link #moveStep(int, Step)} or
	 * {@link #moveSubStep(int, SubStep)} depending on which type of a component is
	 * being moved based on the UID for the given {@link GanttStep}.
	 * 
	 * @param toIndex Target zero based index where to move the step
	 * @param anyStep step or sub step descriptor of the moved step
	 */
	public void moveStep(int toIndex, GanttStep anyStep) {
		moveStep(toIndex, anyStep, false);
	}

	private void moveStep(int toIndex, GanttStep anyStep, boolean fromClient) {
		if(anyStep.isSubstep()) {
			moveSubStep(toIndex, (SubStep) anyStep);
		} else {
			moveStep(toIndex, (Step) anyStep, fromClient);
		}
	}
	
	/**
	 * Move given existing step to the given index. Index is based on the state at
	 * the moment when method is called. Moved step component is removed and
	 * discarded and new step component takes the new position. Existing substep
	 * components are moved to the new step component. Context menus and tooltips
	 * are recreated for the new step component.
	 * 
	 * @param toIndex Target zero based index where to move the step
	 * @param step    step descriptor of the moved step
	 */
    public void moveStep(int toIndex, Step step) {
		moveStep(toIndex, step, false);
	}

	private void moveStep(int toIndex, Step moveStep, boolean fromClient) {
        if (!contains(moveStep)) {
            return;
        }
		String targetStepUid = getStepsList().get(toIndex).getUid();
        int fromIndex = indexOf(moveStep);
        if (!targetStepUid.equals(moveStep.getUid())) {

			if (getCaptionTreeGrid() != null) {
				List<Step> flatSubTree = getFlatSubTreeRecursively(
						getCaptionTreeGrid().getTreeData(), moveStep);
				if (flatSubTree.contains(getStep(targetStepUid))) {
					// reset to old position
					reset();
					return;
				}
				if (fromClient) {
					moveWithRows(targetStepUid, moveStep, flatSubTree.stream().filter(this::contains).toList());
					fireDataChangeEvent(DataEvent.STEP_MOVE, Stream.of(moveStep));
					return;
				}
			} else if (fromClient) {
				if (moveBranchByParents(targetStepUid, moveStep)) {
					fireDataChangeEvent(DataEvent.STEP_MOVE, Stream.of(moveStep));
				}
				return;
			}
			doMoveStep(fromIndex, targetStepUid, moveStep);
        }
    }

	/*
	 * Moves the step moved by the user with its branch, the rows right below it
	 * that are its descendants by Step#getParent(), like the client does without
	 * a caption TreeGrid. The parent decided by the client is set to the step.
	 * Returns false if the step was not moved.
	 */
	private boolean moveBranchByParents(String targetStepUid, Step moveStep) {
		List<Step> branch = getBranchByParents(moveStep);
		if (branch.contains(getStep(targetStepUid))) {
			// reset to old position
			reset();
			return false;
		}
		moveWithRows(targetStepUid, moveStep, branch);
		applyClientDecidedParent(moveStep);
		updateParentUids();
		return true;
	}

	/*
	 * Moves the step to the target step's row and the given rows right after it.
	 * Done as a single change of the steps signal: Flow's client can put elements
	 * in a wrong order when the same children are moved by several changes in one
	 * response.
	 */
	private void moveWithRows(String targetStepUid, Step moveStep, List<Step> rows) {
		List<Step> order = new ArrayList<>(getStepsList());
		int toIndex = indexOf(targetStepUid);
		order.remove(moveStep);
		order.add(toIndex, moveStep);
		reorderRowsAfter(order, moveStep, rows);
	}

	/*
	 * Updates steps to the given order with the given rows moved right after the
	 * step.
	 */
	private void reorderRowsAfter(List<Step> order, Step step, List<Step> rows) {
		order.removeAll(rows);
		order.addAll(order.indexOf(step) + 1, rows);
		stepsSignal.reorder(order);
	}

	/*
	 * Rows right below the step that are its descendants by Step#getParent(), in
	 * row order.
	 */
	private List<Step> getBranchByParents(Step step) {
		List<Step> steps = getStepsList();
		List<Step> branch = new ArrayList<>();
		Set<Step> branchSteps = new HashSet<>(List.of(step));
		for (int i = steps.indexOf(step) + 1; i < steps.size(); i++) {
			Step row = steps.get(i);
			if (!branchSteps.contains(row.getParent())) {
				break;
			}
			branch.add(row);
			branchSteps.add(row);
		}
		return branch;
	}

	/*
	 * Sets the parent decided by the client to the step moved by the user, when
	 * it's a root (null uid) or a step in the Gantt outside the step's subtree.
	 */
	private void applyClientDecidedParent(Step step) {
		if (!clientDecidedParent) {
			return;
		}
		Step parent = clientDecidedParentUid == null ? null : getStep(clientDecidedParentUid);
		if (clientDecidedParentUid != null && parent == null) {
			return;
		}
		for (Step ancestor = parent; ancestor != null; ancestor = ancestor.getParent()) {
			if (ancestor.equals(step)) {
				return;
			}
		}
		step.setParent(parent);
	}

	private void doMoveStep(int fromIndex, String targetStepUid, Step moveStep) {
		if (!targetStepUid.equals(moveStep.getUid())) {
			stepsSignal.moveTo(stepsSignal.peek().get(fromIndex), indexOf(targetStepUid));
		}
	}

	/**
	 * Move given existing substep to the given index. Index is based on the state
	 * at the moment when method is called. Moved substep component is removed and
	 * discarded and new substep component takes the new position as a new children
	 * inside the step component at the new index. {@link SubStep#getOwner()} is
	 * changed to the new owner, and owner step dates are updated by
	 * {@link #updateOwnerDatesBySubStep(SubStep)}. When owner changes, previous
	 * owner's dates are fit to its remaining substeps unless
	 * {@link #isExtendOwnerStepOnly()} is enabled. Other substep component are not
	 * touched. Context menus and tooltips are recreated for the new substep
	 * component.
	 * 
	 * @param toIndex Target zero based index where to move the substep
	 * @param subStep substep descriptor of the moved substep
	 */	
	public void moveSubStep(int toIndex, SubStep subStep) {
		if (!contains(subStep)) {
			return;
		}
		String targetStepUid = getStepsList().get(toIndex).getUid();
		Step previousOwner = subStep.getOwner();
		if (!targetStepUid.equals(previousOwner.getUid())) {
			removeSubStepFromSignal(subStep);
			subStep.setOwner(getStep(targetStepUid));
			subStepsSignals.computeIfAbsent(targetStepUid, k -> new ListSignal<>()).insertLast(subStep);
			if (!isExtendOwnerStepOnly()) {
				fitOwnerDatesToSubSteps(previousOwner);
				refresh(previousOwner.getUid());
			}
		}
		updateOwnerDatesBySubStep(subStep);
    }

	/**
	 * Sets whether moving a substep only extends its owner step. When enabled,
	 * owner step's start and end dates are changed only when the substep is moved
	 * outside the owner's range, and owner is never shrunk. When disabled
	 * (default), owner step's start and end dates are fit to the earliest start and
	 * the latest end date of its substeps.
	 *
	 * @param enabled true to only extend owner step, false to fit owner step to
	 *                its substeps
	 */
	public void setExtendOwnerStepOnly(boolean enabled) {
		this.extendOwnerStepOnly = enabled;
	}

	/**
	 * Returns true if moving a substep only extends its owner step. Default is
	 * false, meaning that owner step dates are fit to its substeps. See
	 * {@link #setExtendOwnerStepOnly(boolean)}.
	 *
	 * @return true if owner step is only extended by its substeps
	 */
	public boolean isExtendOwnerStepOnly() {
		return extendOwnerStepOnly;
	}

	/**
	 * Updates owner step dates by the given substep and refreshes the owner step
	 * component. By default, owner's start and end dates are fit to the earliest
	 * start and the latest end date of its substeps. With
	 * {@link #setExtendOwnerStepOnly(boolean)} enabled, owner dates are only
	 * extended to include the given substep.
	 *
	 * @param subStep Changed substep. Not null.
	 */
	public void updateOwnerDatesBySubStep(SubStep subStep) {
		Objects.requireNonNull(subStep, "Sub step can not be null");
		if (isExtendOwnerStepOnly()) {
			subStep.updateOwnerDatesBySubStep();
		} else {
			fitOwnerDatesToSubSteps(subStep.getOwner());
		}
		refresh(subStep.getOwner().getUid());
	}

	private void fitOwnerDatesToSubSteps(Step owner) {
		ListSignal<SubStep> subSteps = subStepsSignals.get(owner.getUid());
		if (subSteps == null) {
			return;
		}
		subSteps.peekValues().map(SubStep::getStartDate).filter(Objects::nonNull)
				.min(Comparator.naturalOrder()).ifPresent(owner::setStartDate);
		subSteps.peekValues().map(SubStep::getEndDate).filter(Objects::nonNull)
				.max(Comparator.naturalOrder()).ifPresent(owner::setEndDate);
	}

	/**
	 * Removes all given steps if they exists, based on their UIDs.
	 * @param steps collection of steps, null does nothing
	 */
	public void removeSteps(Collection<Step> steps) {
		if(steps != null) {
			removeSteps(steps.stream());
		}
	}
	
	/**
	 * Removes all given steps if they exists, based on their UIDs.
	 * 
	 * @param steps a varargs of steps, null does nothing
	 */
	public void removeSteps(Step... steps) {
		if(steps != null) {
			removeSteps(Stream.of(steps));
		}
	}
	
	/**
	 * Removes all given steps looped through the given Stream if they exists, based
	 * on their UIDs.
	 * 
	 * @param steps Stream of steps, null does nothing
	 */
	public void removeSteps(Stream<Step> steps) {
		if(steps == null) {
			return;
		}
		var list = steps.toList();
		list.forEach(step -> doRemoveStep(step, true));
	}
	
	/**
	 * Removes Step or sub step if it exists, based on the given UID.
	 * 
	 * @param uid Target UID for step or sub step to remove
	 * @return boolean true if step or sub step was removed, false otherwise
	 */	
	public boolean removeAnyStep(String uid) {
		return doRemoveAnyStep(uid, true);
	}
	
	/**
	 * Removes Step or sub step if it exists, based on its UID.
	 * 
	 * @param step Target step or sub step to remove
	 * @return boolean true if step or sub step was removed, false otherwise
	 */
	public boolean removeAnyStep(GanttStep step) {
		return doRemoveAnyStep(step.getUid(), true);
	}
	
	/**
	 * Removes given Step if it exists, based on its UID.
	 * 
	 * @param step Target step to remove
	 * @return boolean true if step was removed, false otherwise
	 */
	public boolean removeStep(Step step) {
		return doRemoveStep(step, true);
	}

	private boolean doRemoveStep(Step step, boolean fireDataEvent) {
		return doRemoveAnyStep(step.getUid(), fireDataEvent);
	}
	
	private boolean doRemoveAnyStep(String uid, boolean fireDataEvent) {
		var removedStepElement = getStepElement(uid);
		if (removedStepElement != null) {
			if (removedStepElement.getModel().isSubstep()) {
				removeSubStepFromSignal((SubStep) removedStepElement.getModel());
				refresh(((SubStep) removedStepElement.getModel()).getOwner().getUid());
			} else {
				removeStepFromSignal((Step) removedStepElement.getModel(), !fireDataEvent);
				if (fireDataEvent) {
					fireDataChangeEvent(DataEvent.STEP_REMOVE, Stream.of((Step) removedStepElement.getModel()));
				}
			}
			return true;
		}
		return false;
	}

	/**
	 * Removes the step from the steps signal. Sub steps are kept when the step is
	 * only hidden, like when a caption TreeGrid row is collapsed.
	 */
	private void removeStepFromSignal(Step step, boolean keepSubSteps) {
		stepsSignal.remove(stepsSignal.peek().get(stepsSignal.peekValues().toList().indexOf(step)));
		var binding = stepElementBindings.remove(step.getUid());
		if (binding != null) {
			binding.remove();
		}
		preCachedStepElements.remove(step.getUid());
		if (!keepSubSteps) {
			var subSteps = subStepsSignals.remove(step.getUid());
			if (subSteps != null) {
				subSteps.peekValues().forEach(subStep -> preCachedStepElements.remove(subStep.getUid()));
			}
		}
	}

	private void removeSubStepFromSignal(SubStep subStep) {
		ListSignal<SubStep> signal = subStepsSignals.get(subStep.getOwner().getUid());
		signal.remove(signal.peek().get(signal.peekValues().toList().indexOf(subStep)));
	}

	private void appendStep(Step step) {
		stepsSignal.insertLast(ensureUID(step));
	}

	private void setupByLocale() {
		getElement().setPropertyList("monthNames", List.of(new DateFormatSymbols(getLocale()).getMonths()));
		getElement().setPropertyList("weekdayNames", List.of(new DateFormatSymbols(getLocale()).getWeekdays()));
		
		// First day of week (1 = sunday, 2 = monday)
		final java.util.Calendar cal = new GregorianCalendar(getLocale());
		getElement().setProperty("firstDayOfWeek", cal.getFirstDayOfWeek());
	}

	/**
	 * Reset given datetime to timeline minimum for the given resolution.
	 * 
	 * @param dateTime Target datetime
	 * @return Truncated {@link LocalDateTime} or null with a null date.
	 * @see {@link GanttUtil#resetTimeToMin(LocalDateTime, Resolution)}
	 */
	LocalDateTime resetTimeToMin(LocalDateTime dateTime) {
		return GanttUtil.resetTimeToMin(dateTime, getResolution());
	}

	/**
	 * Reset given datetime to timeline maximum for the given resolution.
	 * 
	 * @param dateTime Target datetime
	 * @return Truncated {@link LocalDateTime} or null with a null date.
	 * @see {@link GanttUtil#resetTimeToMax(LocalDateTime, Resolution)}
	 */
	LocalDateTime resetTimeToMax(LocalDateTime dateTime, boolean exclusive) {
		return GanttUtil.resetTimeToMax(dateTime, getResolution(), exclusive);
	}

	/**
	 * Returns {@link StepElement} by <code>uid</code>. Includes sub-steps.
	 * Creates new element if not yet created.
	 */
	public StepElement getStepElement(String uid) {
		return getStepElementOptional(uid).orElseGet(() -> {
			var step = getAnyStep(uid);
			if (step != null) {
				StepElement stepElement = preCachedStepElements.get(uid);
				if (stepElement == null) {
					stepElement = createStepElement(step);
				}
				preCachedStepElements.put(uid, stepElement);
				return stepElement;
			}
			return null;
		});
	}
	
	/**
	 * Returns {@link StepElement} wrapped in {@link Optional} by <code>uid</code>. Includes sub-steps.
	 */
	public Optional<StepElement> getStepElementOptional(String uid) {
		return getFlatStepElements().filter(step -> Objects.equals(uid, step.getUid())).findFirst();
	}
	
	/**
	 * Returns {@link StepElement} stream excluding sub-steps.
	 */
    public Stream<StepElement> getStepElements() {
		return getChildren().filter(child -> child instanceof StepElement).map(StepElement.class::cast);
	}
    
	/**
	 * Returns {@link Step} stream excluding sub-steps.
	 */
    public Stream<Step> getSteps() {
		return stepsSignal.peekValues();
	}
    
	/**
	 * Returns a list of {@link Step} objects excluding sub-steps.
	 */
    public List<Step> getStepsList() {
    	return getSteps().collect(Collectors.toList());
    }
    
    /**
     * Returns {@link StepElement} stream of all steps including sub steps. 
     */
	public Stream<StepElement> getFlatStepElements() {
		Stream.Builder<StepElement> streamBuilder = Stream.builder();
		getStepElements().forEach(step -> {
			streamBuilder.add(step);
			step.getChildren().filter(child -> child instanceof StepElement).map(StepElement.class::cast)
					.forEach(streamBuilder::add);
		});
		return streamBuilder.build();
	}

	public Stream<GanttStep> getFlatSteps() {
		Stream.Builder<GanttStep> streamBuilder = Stream.builder();
		getSteps().forEach(step -> {
			streamBuilder.add(step);
			if(subStepsSignals.containsKey(step.getUid())) {
				subStepsSignals.get(step.getUid()).peekValues().forEach(streamBuilder::add);
			}
		});
		return streamBuilder.build();
	}
    
	/**
	 * Returns {@link StepElement} stream for the given step UID.
	 * @param forStepUid Target step UID
	 * @return {@link StepElement} {@link Stream}
	 */
	public Stream<StepElement> getSubStepElements(String forStepUid) {
		StepElement stepEl = getStepElement(forStepUid);
		if (stepEl != null) {
			return stepEl.getChildren().filter(child -> child instanceof StepElement).map(StepElement.class::cast);
		}
		return Stream.empty();
	}
	
	/**
	 * Returns {@link StepElement} stream of all sub-steps.
	 */
    public Stream<StepElement> getSubStepElements() {
		return getStepElements().flatMap(step -> step.getChildren().filter(child -> child instanceof StepElement))
				.map(StepElement.class::cast);
	}

	/**
	 * Returns {@link SubStep} stream of all sub-steps.
	 */
	public Stream<SubStep> getSubSteps() {
		return subStepsSignals.values().stream().flatMap(ListSignal::peekValues);
	}

	/**
	 * Returns true if given UID matches with any existing step including sub step.
	 * 
	 * @param targetUid Target UID
	 * @return boolean true if UID exists
	 */
    public boolean contains(String targetUid) {
        return getFlatSteps()
        		.anyMatch(step -> step.getUid().equals(targetUid));
    }
    
	/**
	 * Returns true if given {@link GanttStep}'s UID matches with any existing step
	 * including sub step.
	 * 
	 * @param targetStep Target step or sub step
	 * @return boolean true if UID exists
	 */
    public boolean contains(GanttStep targetStep) {
        return getFlatStepElements()
        		.anyMatch(step -> step.getUid().equals(targetStep.getUid()));
    }
    
	/**
	 * Returns true if given {@link Step}'s UID matches with any existing step
	 * excluding sub step.
	 * 
	 * @param targetStep Target step
	 * @return boolean true if step with the UID exists
	 */
	public boolean contains(Step targetStep) {
		return contains(getSteps(), targetStep.getUid());
    }
	
	/**
	 * Returns true if given {@link SubStep}'s UID matches with any existing sub step.
	 * 
	 * @param targetSubStep Target sub step
	 * @return boolean true if sub step with the UID exists
	 */	
	public boolean contains(SubStep targetSubStep) {
		return contains(getSubSteps(), targetSubStep.getUid());
    }

	private boolean contains(Stream<? extends GanttStep> stream, String targetUid) {
		return stream
				.anyMatch(step -> step.getUid().equals(targetUid));
    }

	/**
	 * Returns a zero based index of the given {@link Step}.
	 * 
	 * @param step Target {@link Step}
	 * @return zero based index
	 */
	public int indexOf(Step step) {
		return indexOf(step.getUid());
	}
	
	/**
	 * Returns a zero based index of the given UID for a step or sub step. For sub
	 * steps index is based on the owner step.
	 * 
	 * @param stepUid Target UID
	 * @return zero based index
	 */
    public int indexOf(String stepUid) {
    	GanttStep step = getAnyStep(stepUid);
    	if(step.isSubstep()) {
    		step = ((SubStep) step).getOwner();
    	}
		return stepsSignal.peekValues().toList().indexOf((Step) step);
    }
    
	/**
	 * Returns {@link SubStep} by the UID or null if it doesn't exist.
	 * 
	 * @param uid Target UID
	 * @return {@link SubStep} or null
	 */
    public SubStep getSubStep(String uid) {
		return getSubSteps().filter(step -> Objects.equals(uid, step.getUid())).findFirst()
				.orElse(null);
	}
    
	/**
	 * Returns {@link Step} by the UID or null if it doesn't exist.
	 * 
	 * @param uid Target UID
	 * @return {@link Step} or null
	 */	
	public Step getStep(String uid) {
		return stepsSignal.peekValues().filter(step -> Objects.equals(uid, step.getUid())).findFirst().orElse(null);
	}
    
	/**
	 * Returns {@link GanttStep} by <code>uid</code>. Including sub-steps.
	 */
    public GanttStep getAnyStep(String uid) {
    	return getFlatSteps().filter(step -> Objects.equals(uid, step.getUid())).findFirst()
				.orElse(null);
    }

	/**
	 * Updates sub step start and end dates for moved owner step. Sub steps are
	 * shifted so that the earliest sub step starts at the owner's start date.
	 * 
	 * @param stepUid Target owner step UID
	 * @deprecated Doesn't keep the sub steps' offsets to the owner. Use
	 *             {@link #updateSubStepsByMovedOwner(String, LocalDateTime)}
	 *             instead.
	 */
	@Deprecated
    public void updateSubStepsByMovedOwner(String stepUid) {
    	Step step = getStep(stepUid);
		// update sub-steps by moved owner
		LocalDateTime previousStart = getSubStepElements(stepUid).map(StepElement::getModel)
				.map(GanttStep::getStartDate).min(Comparator.naturalOrder()).orElse(step.getStartDate());
		Duration delta = Duration.between(previousStart, step.getStartDate());
		getSubStepElements(stepUid).forEach(substep -> {
			substep.getModel().setStartDate(substep.getModel().getStartDate().plus(delta));
			substep.getModel().setEndDate(substep.getModel().getEndDate().plus(delta));
			substep.refresh();
		});
    }

	/**
	 * Updates sub step start and end dates for moved owner step. Sub steps are
	 * shifted by the same amount as the owner's start date moved from the given
	 * previous start date, so their offsets to the owner are kept.
	 * 
	 * @param stepUid           Target owner step UID
	 * @param previousStartDate Owner's start date before it was moved
	 */
	public void updateSubStepsByMovedOwner(String stepUid, LocalDateTime previousStartDate) {
		Step step = getStep(stepUid);
		ListSignal<SubStep> subSteps = subStepsSignals.get(stepUid);
		if (step == null || subSteps == null || previousStartDate == null) {
			return;
		}
		Duration delta = Duration.between(previousStartDate, step.getStartDate());
		if (delta.isZero()) {
			return;
		}
		subSteps.peekValues().forEach(subStep -> {
			subStep.setStartDate(subStep.getStartDate().plus(delta));
			subStep.setEndDate(subStep.getEndDate().plus(delta));
			refresh(subStep.getUid());
		});
	}
    
	/**
	 * Refresh target step element if it exists.
	 * 
	 * @param uid Target step UID
	 */
	public void refresh(String uid) {
		var stepElement = getStepElement(uid);
		if (stepElement != null) {
			stepElement.refresh();
			updateParentUid(stepElement);
		}
	}
    
	/**
     * Ensures that given step has UID. If not, then generates one.
     */
    protected <T extends GanttStep> T ensureUID(T step) {
        if (step == null) {
            return null;
        }
        if (step.getUid() == null || step.getUid().isEmpty()) {
            step.setUid(UUID.randomUUID().toString());
        }
        return step;
    }
    
    @Override
    public void setWidth(String width) {
    	getElement().getStyle().set("--gantt-element-width", Objects.requireNonNullElse(width, "auto"));
    	getElement().callJsFunction("updateSize");
    }
    
    @Override
    public void setHeight(String height) {
    	getElement().getStyle().set("--gantt-element-height", Objects.requireNonNullElse(height, "auto"));
    	getElement().callJsFunction("updateSize");
    }
    
	/**
	 * Adds dynamic context menu for the background and the steps. It opens with the
	 * secondary mouse button or a long touch. Builder is responsible for rebuilding
	 * the context menu items for the given target each time before the menu opens.
	 * <p>
	 * Sub steps, and steps, with a context menu of their own (see
	 * {@link StepElement#addContextMenu}) open that instead.
	 *
	 * @param builder Context menu builder with {@link ContextMenu} instance to
	 *                build and the target where it was opened. Not null.
	 * @return the added context menu
	 */
	public ContextMenu addContextMenu(SerializableBiConsumer<ContextMenu, GanttTarget> builder) {
		Objects.requireNonNull(builder, "builder must not be null");
		ContextMenu contextMenu = new ContextMenu() {
			@Override
			protected boolean onBeforeOpenMenu(ObjectNode eventDetail) {
				builder.accept(this, toGanttTarget(eventDetail));
				GanttUtil.renderContextMenuItems(this);
				return super.onBeforeOpenMenu(eventDetail);
			}
		};
		contextMenu.setTarget(this);
		return contextMenu;
	}

	private static GanttTarget toGanttTarget(JsonNode detail) {
		JsonNode index = detail.path("index");
		String date = textOrNull(detail, "date");
		return new GanttTarget(index.isNumber() ? index.asInt() : null, textOrNull(detail, "rowUid"),
				textOrNull(detail, "uid"), date != null ? GanttUtil.parseLocalDateTime(date) : null);
	}

	private static String textOrNull(JsonNode data, String key) {
		JsonNode value = data.path(key);
		return value.isString() ? value.asString() : null;
	}

	public Registration addGanttClickListener(ComponentEventListener<GanttClickEvent> listener) {
		return addListener(GanttClickEvent.class, listener);
	}
	
	public Registration addStepClickListener(ComponentEventListener<StepClickEvent> listener) {
		return addListener(StepClickEvent.class, listener);
	}
	
	public Registration addStepMoveListener(ComponentEventListener<StepMoveEvent> listener) {
		moveListeners.add(listener);
		return new Registration() {
			@Override
			public void remove() {
				moveListeners.remove(listener);
			}
		};
	}

	private void fireMoveListeners(StepMoveEvent event) {
		moveListeners.forEach(listener -> listener.onComponentEvent(event));
	}
	
	public Registration addStepResizeListener(ComponentEventListener<StepResizeEvent> listener) {
		return addListener(StepResizeEvent.class, listener);
	}
	
	public Registration addDataChangeListener(ComponentEventListener<GanttDataChangeEvent> listener) {
		return addListener(GanttDataChangeEvent.class, listener);
	}
	
	/**
	 * Builds a new {@link Grid} instance with a single column that renders text
	 * based on the step caption. {@link Grid} will be kept in sync with the Gantt
	 * steps. Instance is available then with {@link #getCaptionGrid()}. This does
	 * not attach component to any layout.
	 * 
	 * @param header Header of the column
	 * @return A new {@link Grid} instance
	 */
	public Grid<Step> buildCaptionGrid(String header) {
		removeCaptionGrid();
		var grid = new Grid<Step>();
		this.captionGrid = grid;
		grid.getStyle().set("--gantt-caption-grid-row-height", "30px");
		grid.addClassName("gantt-caption-grid");
		grid.addColumn(LitRenderer.<Step>of("<span>${item.caption}</span>").withProperty("caption", Step::getCaption))
				.setHeader(header).setResizable(true);
		captionGridColumnResizeListener = grid.addColumnResizeListener(event -> {
			if(event.isFromClient()) {
				refreshForHorizontalScrollbar();
			}
		});
		grid.setItems(query -> getSteps().skip(query.getOffset()).limit(query.getLimit()));
		captionGridDataChangeListener = addDataChangeListener(event -> {
			grid.getLazyDataView().refreshAll();
			refreshForHorizontalScrollbar();
		});
		registerCaptionGridScrollElement(grid);
		refreshForHorizontalScrollbar();
		return grid;
	}

	/**
	 * Builds a new {@link TreeGrid} instance with a single column that renders text
	 * based on the step caption. {@link TreeGrid} will be kept in sync with the Gantt
	 * steps. Instance is available then with {@link #getCaptionGrid()}. This does
	 * not attach component to any layout. 
	 * 
	 * @param header Header of the column
	 * @return A new {@link TreeGrid} instance
	 */
	public TreeGrid<Step> buildCaptionTreeGrid(String header) {
		removeCaptionGrid();
		TreeData<Step> treeData = buildTreeDataByParents();
		var grid = new TreeGrid<Step>();
		this.captionGrid = grid;
		grid.getStyle().set("--gantt-caption-grid-row-height", "30px");
		grid.addClassName("gantt-caption-grid");
		grid.addHierarchyColumn(Step::getCaption)
				.setHeader(header).setResizable(true).setSortable(false);
		captionGridColumnResizeListener = grid.addColumnResizeListener(event -> {
			if (event.isFromClient()) {
				refreshForHorizontalScrollbar();
			}
		});
		var dataProvider = new TreeDataProvider<>(treeData,
				HierarchicalDataProvider.HierarchyFormat.FLATTENED);
		grid.setDataProvider(dataProvider);
		// all steps are shown, so expand the parents before listening to expands
		grid.expand(getStepsList().stream().filter(step -> !treeData.getChildren(step).isEmpty()).toList());
		updateParentUids();
		captionTreeGridExpandListener = grid.addExpandListener(event -> {
			addChildStepRecursively(grid, event.getItems(), new AtomicInteger(), false);
			updateParentUids();
		});
		captionTreeGridCollapseListener = grid.addCollapseListener(event -> {
			removeChildStepRecursively(grid, event.getItems());
		});
		captionGridDataChangeListener = addDataChangeListener(event -> {
			switch (event.getDataEvent()) {
				case STEP_ADD:
					event.getSteps().forEach(step -> handleTreeDataAdd(treeData, step));
					break;
				case STEP_REMOVE:
					event.getSteps().forEach(step -> {
						removeChildStepRecursively(getCaptionTreeGrid(), step);
						grid.getTreeData().removeItem(step);
					});
					break;
				case STEP_MOVE:
					event.getSteps().forEach(step -> handleTreeDataMove(grid.getTreeData(), step));
					break;
				default:
					break;
			}
			grid.getDataProvider().refreshAll();
			updateParentUids();
			refreshForHorizontalScrollbar();
		});
		registerCaptionGridScrollElement(grid);
		refreshForHorizontalScrollbar();
		return grid;
	}
	
	/*
	 * Tree data of the steps by Step#getParent(). A parent must be an earlier step
	 * in the Gantt, otherwise the step is a root. Steps are reordered to the
	 * order of the tree when needed.
	 */
	private TreeData<Step> buildTreeDataByParents() {
		TreeData<Step> treeData = new TreeData<>();
		for (Step step : getStepsList()) {
			Step parent = step.getParent();
			treeData.addItem(parent != null && treeData.contains(parent) ? parent : null, step);
		}
		List<Step> treeOrder = new ArrayList<>();
		addFlatTreeOrder(treeData, treeData.getRootItems(), treeOrder);
		if (!treeOrder.equals(getStepsList())) {
			stepsSignal.reorder(treeOrder);
		}
		return treeData;
	}

	private void addFlatTreeOrder(TreeData<Step> treeData, List<Step> steps, List<Step> order) {
		for (Step step : steps) {
			order.add(step);
			addFlatTreeOrder(treeData, treeData.getChildren(step), order);
		}
	}

	protected void handleTreeDataAdd(TreeData<Step> treeData, Step step) {
		treeData.addRootItems(step);
		int index = indexOf(step);
		if (getStepsList().stream().skip(index + 1L).noneMatch(treeData::contains)) {
			return; // appended at the end: stays as the last root
		}
		int flatSiblingIndex = index - 1;
		if (flatSiblingIndex >= 0) {
			Step flatSibling = getStepsList().get(flatSiblingIndex);
			if (getCaptionTreeGrid().isExpanded(flatSibling)) {
				treeData.setParent(step, flatSibling);
				treeData.moveAfterSibling(step, null);
			} else {
				treeData.setParent(step, treeData.getParent(flatSibling));
				treeData.moveAfterSibling(step, flatSibling);
			}
		} else {
			treeData.moveAfterSibling(step, null);
		}
	}

	protected void handleTreeDataMove(TreeData<Step> treeData, Step step) {
		Step oldParent = treeData.getParent(step);
		Step newParent = null;
		int index = indexOf(step);
		Step prevNewSibling = null;
		Step nextNewSibling = null;
		if (isClientDecidedParentValid(treeData, step)) {
			newParent = clientDecidedParentUid == null ? null : getStep(clientDecidedParentUid);
			treeData.setParent(step, newParent);
			treeData.moveAfterSibling(step, findPreviousSibling(treeData, index, newParent));
		} else if (index > 0) {
			List<Step> oldFlatSubTree = getFlatSubTreeRecursively(treeData, step);
			var stepList = getStepsList();
			prevNewSibling = stepList.get(index - 1);
			// the step's visible child rows are already moved with it
			nextNewSibling = stepList.stream().skip(index + 1L).filter(row -> !oldFlatSubTree.contains(row))
					.findFirst().orElse(null);
			if (!oldFlatSubTree.contains(prevNewSibling)) {
				if (nextNewSibling == null) {
					// moved to the bottom: last root step
					prevNewSibling = treeData.getRootItems().stream().filter(root -> !root.equals(step))
							.reduce((first, second) -> second).orElse(null);
				} else if (Objects.equals(prevNewSibling, oldParent)) {
					newParent = prevNewSibling;
					prevNewSibling = null;
				} else if (prevNewSibling != null && nextNewSibling != null
						&& Objects.equals(prevNewSibling, treeData.getParent(nextNewSibling))) {
					newParent = prevNewSibling;
					prevNewSibling = null;
				} else {
					newParent = treeData.getParent(prevNewSibling);
				}
				treeData.setParent(step, newParent);
				treeData.moveAfterSibling(step, prevNewSibling);
			} else {
				prevNewSibling = null;
			}
		} else {
			treeData.setParent(step, newParent);
			treeData.moveAfterSibling(step, null);
		}
		if (getCaptionTreeGrid().isExpanded(step)) {
			// children of a collapsed step are not in the Gantt
			List<Step> visibleSubTree = getFlatSubTreeRecursively(treeData, step).stream().filter(this::contains)
					.toList();
			reorderRowsAfter(new ArrayList<>(getStepsList()), step, visibleSubTree);
		}
	}

	/*
	 * True when the client decided the parent of the step moved by the user,
	 * and the parent is a root (null uid) or a step outside the step's subtree.
	 */
	private boolean isClientDecidedParentValid(TreeData<Step> treeData, Step step) {
		if (!clientDecidedParent) {
			return false;
		}
		if (clientDecidedParentUid == null) {
			return true;
		}
		Step parent = getStep(clientDecidedParentUid);
		return parent != null && !parent.equals(step) && treeData.contains(parent)
				&& !getFlatSubTreeRecursively(treeData, step).contains(parent);
	}

	/*
	 * Last step before the given index in the flat order with the given parent,
	 * or null if the step at the index is the parent's first child.
	 */
	private Step findPreviousSibling(TreeData<Step> treeData, int index, Step parent) {
		var stepList = getStepsList();
		for (int i = index - 1; i >= 0; i--) {
			Step candidate = stepList.get(i);
			if (candidate.equals(parent)) {
				return null;
			}
			if (Objects.equals(parent, treeData.getParent(candidate))) {
				return candidate;
			}
		}
		return null;
	}

	/*
	 * Recreates the step rows in the current order, to undo a move done only in
	 * the client.
	 */
	private void reset() {
		var all = stepsSignal.peekValues();
		getStepElements().forEach(step -> preCachedStepElements.put(step.getUid(), step));
		stepsSignal.clear();
		all.forEach(stepsSignal::insertLast);
	}
	/**
	 * Expands all child steps directed by the caption TreeGrid's hierarchical data source.
	 */
	public void expand(Step item) {
		expand(List.of(item));
	}

	/**
	 * Expands all child steps directed by the caption TreeGrid's hierarchical data source.
	 */
	public void expand(Step item, boolean expandWholeSubTree) {
		expand(List.of(item), expandWholeSubTree);
	}

	/**
	 * Expands all child steps directed by the caption TreeGrid's hierarchical data source.
	 */
	public void expand(Collection<Step> items) {
		expand(items, true);
	}

		/**
	 * Expands all child steps directed by the caption TreeGrid's hierarchical data source.
	 */
	public void expand(Collection<Step> items, boolean expandWholeSubTree) {
		if(getCaptionTreeGrid() == null) {
			return;
		}
		addChildStepRecursively(getCaptionTreeGrid(), items, new AtomicInteger(), expandWholeSubTree);
	}

	private void addChildStepRecursively(TreeGrid<Step> grid, Collection<Step> items, AtomicInteger index, boolean expandWholeSubTree) {
		items.forEach(item -> addChildStepRecursively(grid, item, index, expandWholeSubTree));
	}

	private void addChildStepRecursively(TreeGrid<Step> grid, Step item, AtomicInteger index, boolean expandWholeSubTree) {
		var dataProvider = grid.getDataProvider();
		if (!dataProvider.hasChildren(item)) {
			return;
		}
		if(!expandWholeSubTree && !grid.isExpanded(item)) {
			return;
		}
		if (index.get() == 0) {
			index.set(getStepsList().indexOf(item) + 1);
		}
		for (Step child : grid.getTreeData().getChildren(item)) {
			addStep(index.get(), child, false);
			index.incrementAndGet();
			addChildStepRecursively(grid, child, index, expandWholeSubTree);
		}
	}

	private List<Step> getFlatSubTreeRecursively(TreeData<Step> treeData, Step step) {
		List<Step> steps = new ArrayList<>();
		if (treeData.contains(step)) {
			for (Step child : treeData.getChildren(step)) {
				steps.add(child);
				steps.addAll(getFlatSubTreeRecursively(treeData, child));
			}
		}
		return steps;
	}

	/**
	 * Remove all child steps directed by the TreeGrid's hierarchical data
	 * source.
	 */
	private void removeChildStepRecursively(TreeGrid<Step> grid, Collection<Step> items) {
		items.stream().forEach(item -> removeChildStepRecursively(grid, item));
	}

	/**
	 * Remove all child steps directed by the TreeGrid's hierarchical data
	 * source.
	 */
	private void removeChildStepRecursively(TreeGrid<Step> grid, Step step) {
		var dataProvider = grid.getDataProvider();
		if (dataProvider.hasChildren(step)) {
			for (Step child : grid.getTreeData().getChildren(step)) {
				doRemoveStep(child, false);
				removeChildStepRecursively(grid, child);
			}
		}
	}

	/**
	 * Remove caption {@link Grid} instance if it exists. Grid will not be kept in
	 * sync with the Gantt after calling this. Steps of a caption {@link TreeGrid}
	 * become a flat list, with no parent in {@link Step#getParent()}. This does
	 * not detach component from the layout. Synchronized Grid can be created with
	 * {@link #buildCaptionGrid(String)} or {@link #buildCaptionTreeGrid(String)}.
	 */
	public void removeCaptionGrid() {
		if(captionGrid != null) {
			captionGridDataChangeListener.remove();
			captionGridColumnResizeListener.remove();
			if (captionTreeGridExpandListener != null) {
				captionTreeGridExpandListener.remove();
				captionTreeGridCollapseListener.remove();
				captionTreeGridExpandListener = null;
				captionTreeGridCollapseListener = null;
				// steps become a flat list without the tree grid's hierarchy
				var treeData = getCaptionTreeGrid().getTreeData();
				syncParentsRecursively(treeData, treeData.getRootItems(), null, true);
			}
			captionGridScrollRegistration.remove();
			captionGrid = null;
			updateParentUids();
		}
	}
	
	/**
	 * Get caption {@link Grid} instance or null if it's not set. See
	 * {@link #buildCaptionGrid(String)} and {@link #buildCaptionTreeGrid(String)}.
	 * 
	 * @return {@link Grid} instance or null
	 */
	public Grid<Step> getCaptionGrid() {
		return captionGrid;
	}

	/**
	 * Get caption {@link TreeGrid} instance or null if it's not set. See
	 * {@link #buildCaptionTreeGrid(String)}.
	 * 
	 * @return {@link Grid} instance or null
	 */
	public TreeGrid<Step> getCaptionTreeGrid() {
		return captionGrid instanceof TreeGrid ? (TreeGrid<Step>) captionGrid : null;
	}

	/**
	 * Registers the caption grid's table as the gantt's scroll element and keeps
	 * the grid in line with the gantt. See gantt-caption-grid.js. Both elements
	 * register, as either of them can be detached and get a new element in the
	 * browser when attached again. The other one is null if it's not attached.
	 */
	private void registerCaptionGridScrollElement(Grid<Step> grid) {
		captionGridScrollRegistration = Registration.combine(
				getElement().addJsInitializer(
						"return $0 && window.Vaadin.Flow.tltvGanttCaptionGrid.register(this, $0);", grid.getElement()),
				grid.getElement().addJsInitializer(
						"return $0 && window.Vaadin.Flow.tltvGanttCaptionGrid.register($0, this);", getElement()));
	}

	private void refreshForHorizontalScrollbar() {
		if(captionGrid == null) {
			return;
		}
		getElement().executeJs("window.Vaadin.Flow.tltvGanttCaptionGrid.refresh(this)");
	}
	
	private void fireDataChangeEvent(DataEvent eventType, Stream<Step> steps) {
		fireEvent(new GanttDataChangeEvent(this, eventType, steps));
	}
	
}
