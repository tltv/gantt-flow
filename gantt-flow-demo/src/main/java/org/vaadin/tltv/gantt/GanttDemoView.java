package org.vaadin.tltv.gantt;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TimeZone;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.vaadin.tltv.gantt.element.StepElement;
import org.vaadin.tltv.gantt.event.GanttClickEvent;
import org.vaadin.tltv.gantt.event.StepClickEvent;
import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.model.Resolution;
import org.vaadin.tltv.gantt.model.Step;
import org.vaadin.tltv.gantt.model.SubStep;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.page.ColorScheme;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.dom.Style.Display;
import com.vaadin.flow.dom.Style.Position;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.theme.aura.Aura;
import com.vaadin.flow.theme.lumo.Lumo;

@Route("")
public class GanttDemoView extends VerticalLayout {

	private static final List<String> STEP_COLORS = List.of("blue", "green", "red", "orange", "yellow",
			"purple", "teal", "pink", "lime", "mint", "cyan", "indigo", "magenta", "brown", "slate", "olive");
	private static final Random RANDOM = new Random();

	private Gantt gantt;
	private FlexLayout scrollWrapper;
	private Grid<Step> grid;
	private TreeGrid<Step> treeGrid;
	/* Parents of the child steps in the latest TreeGrid, see restoreHierarchy. */
	private final Map<Step, Step> rememberedParents = new HashMap<>();
	
	private DatePicker startDateField;
	private DatePicker endDateField;
	private TimePicker startTimeField;
	private TimePicker endTimeField;
	
	private SizeOption size = SizeOption.FULL_WIDTH;
	private int stepCounter;

	private Registration themeStyleSheet;
	private Registration demoStyleSheet;

	public GanttDemoView() {
		setWidthFull();
		applyTheme(getSelectedTheme());

		gantt = createGantt();
		gantt.setWidth("80%");
		buildCaptionTreeGrid();
				
		Div controlPanel = buildControlPanel();

		scrollWrapper = new FlexLayout();
    	scrollWrapper.setId("scroll-wrapper");
    	scrollWrapper.setMinHeight("0");
    	scrollWrapper.setWidthFull();
    	scrollWrapper.add(
    			treeGrid, 
    			gantt);
    	scrollWrapper.setFlexGrow(1, gantt); // fills the frame when the caption grid is hidden
    	
        add(controlPanel, scrollWrapper);
	}

	private void buildCaptionGrid() {
		grid = gantt.buildCaptionGrid("Task");
		grid.setWidth("20%");
		grid.setAllRowsVisible(true);
		grid.getStyle().set("--gantt-caption-grid-row-height", "40px");
	}

	private void buildCaptionTreeGrid() {
		treeGrid = gantt.buildCaptionTreeGrid("Task");
		treeGrid.setWidth("20%");
		treeGrid.setAllRowsVisible(true);
		treeGrid.getStyle().set("--gantt-caption-grid-row-height", "40px");
	}

	/**
	 * Remembers the TreeGrid's hierarchy before the TreeGrid is removed. Collapsed
	 * steps are expanded, as their child steps would otherwise be lost from the
	 * Gantt.
	 */
	private void rememberHierarchy() {
		rememberedParents.clear();
		rememberChildren(treeGrid.getTreeData().getRootItems());
	}

	private void rememberChildren(List<Step> parents) {
		for (Step parent : parents) {
			List<Step> children = treeGrid.getTreeData().getChildren(parent);
			if (!children.isEmpty()) {
				treeGrid.expand(parent);
				children.forEach(child -> rememberedParents.put(child, parent));
				rememberChildren(children);
			}
		}
	}

	/**
	 * Restores the remembered hierarchy before a new TreeGrid is built. A step gets
	 * its parent back only if it's still in the parent's branch, right below the
	 * parent or its other descendants. Otherwise it becomes a root step, so the
	 * current order of the rows never changes.
	 */
	private void restoreHierarchy() {
		Step previous = null;
		for (Step step : gantt.getStepsList()) {
			Step remembered = rememberedParents.get(step);
			Step parent = remembered == null ? null : previous;
			while (parent != null && !parent.equals(remembered)) {
				parent = parent.getParent();
			}
			step.setParent(parent);
			previous = step;
		}
	}

	private Gantt createGantt() {
		Gantt gantt = new Gantt();
		gantt.setResolution(Resolution.Day);
		gantt.setLocale(UI.getCurrent().getLocale());
		gantt.setTimeZone(TimeZone.getDefault());
		gantt.setLiveRowReordering(true);
		gantt.setHierarchyLinesVisible(true);
		gantt.setKeyboardNavigation(true);
		gantt.setCurrentTimeVisible(true);

		// Initial steps: a website redesign project showcasing different step features.
		// The project follows the current date: kickoff is done and requirements are in progress.
		LocalDate projectStart = LocalDate.now().minusDays(3);
		Step kickoff = createStep("Project kickoff", "blue", projectStart, projectStart.plusDays(2));
		Step requirements = createStep("Requirements", "teal", projectStart.plusDays(2), projectStart.plusDays(13));
		Step design = createStep("Design", "purple", projectStart.plusDays(13), projectStart.plusDays(29));
		Step development = createStep("Development", "green", projectStart.plusDays(29), projectStart.plusDays(65));
		Step content = createStep("Content migration", "yellow", projectStart.plusDays(47), projectStart.plusDays(72));
		Step testing = createStep("Testing", "orange", projectStart.plusDays(61), projectStart.plusDays(79));
		Step launch = createStep("Launch", "red", projectStart.plusDays(82), projectStart.plusDays(85));
		Step retrospective = createStep("Retrospective", "slate", projectStart.plusDays(86), projectStart.plusDays(90));

		SubStep wireframes = createSubStep(design, "Wireframes", "indigo", projectStart.plusDays(13),
				projectStart.plusDays(19));
		SubStep visualDesign = createSubStep(design, "Visual design", "magenta", projectStart.plusDays(19),
				projectStart.plusDays(27));
		SubStep designReview = createSubStep(design, "Design review", "pink", projectStart.plusDays(27),
				projectStart.plusDays(29));

		// A branch with two levels of child steps, shown as a hierarchy in the caption TreeGrid.
		Step mobileApp = createStep("Mobile app", "cyan", projectStart.plusDays(5), projectStart.plusDays(43));
		Step prototype = createChildStep(mobileApp, "Prototype", "mint", projectStart.plusDays(5),
				projectStart.plusDays(13));
		Step implementation = createChildStep(mobileApp, "Implementation", "lime", projectStart.plusDays(13),
				projectStart.plusDays(35));
		Step iosApp = createChildStep(implementation, "iOS app", "indigo", projectStart.plusDays(13),
				projectStart.plusDays(28));
		Step androidApp = createChildStep(implementation, "Android app", "olive", projectStart.plusDays(18),
				projectStart.plusDays(35));
		Step storeRelease = createChildStep(mobileApp, "Store release", "pink", projectStart.plusDays(35),
				projectStart.plusDays(43));

		Stream.of(kickoff, requirements, design, development, content, testing, launch, retrospective, mobileApp,
				prototype, implementation, iosApp, androidApp, storeRelease).forEach(gantt::addStep);
		Stream.of(wireframes, visualDesign, designReview).forEach(gantt::addSubStep);

		// Show the range from a bit before today until a bit after the latest step ends.
		gantt.setStartDate(LocalDate.now().minusDays(7));
		gantt.setEndDate(retrospective.getEndDate().toLocalDate().plusDays(14));

		gantt.addGanttClickListener(this::onGanttBackgroundClick);
		gantt.addStepClickListener(this::onGanttStepClick);
		gantt.addStepMoveListener(event -> {
			Notification.show("Moved step : " + event.getAnyStep().getCaption());
			
			// dates and position are synchronized automatically to server side model
		});
		gantt.addStepResizeListener(event -> {
			Notification.show("Resized step : " + event.getAnyStep().getCaption());
			
			event.getAnyStep().setStartDate(event.getStart());
			event.getAnyStep().setEndDate(event.getEnd());
			
			if(event.getAnyStep().isSubstep()) {
				event.getSource().updateOwnerDatesBySubStep((SubStep) event.getAnyStep());
			}
		});
		
		// Tooltips show the full caption, which may be cut off in a short step, and an optional description.
		addCaptionTooltip(gantt, kickoff, "Kickoff meeting with the stakeholders");
		addCaptionTooltip(gantt, requirements, null);
		addCaptionTooltip(gantt, design, null);
		addCaptionTooltip(gantt, development, "Front end and back end implementation");
		addCaptionTooltip(gantt, content, "Move existing pages to the new site");
		addCaptionTooltip(gantt, testing, null);
		addCaptionTooltip(gantt, launch, "Go-live of the new website");
		addCaptionTooltip(gantt, retrospective, null);
		addCaptionTooltip(gantt, mobileApp, "Companion app for the new website");
		addCaptionTooltip(gantt, prototype, null);
		addCaptionTooltip(gantt, implementation, null);
		addCaptionTooltip(gantt, iosApp, null);
		addCaptionTooltip(gantt, androidApp, null);
		addCaptionTooltip(gantt, storeRelease, null);
		addCaptionTooltip(gantt, wireframes, null);
		addCaptionTooltip(gantt, visualDesign, null);
		addCaptionTooltip(gantt, designReview, "Stakeholders approve the final design");

		// Progress bars
		gantt.getStepElement(kickoff.getUid()).add(createProgressBar(100));
		gantt.getStepElement(requirements.getUid()).add(createProgressBar(30));
		gantt.getStepElement(wireframes.getUid()).add(createProgressBar(0));
		gantt.getStepElement(development.getUid()).add(createProgressBar(0));

		// Add dynamic context menu for gantt background and steps.
		addDynamicBackgroundContextMenu(gantt);

		// Add dynamic context menu for sub steps
		Stream.of(wireframes, visualDesign, designReview)
				.forEach(subStep -> addDynamicSubStepContextMenu(gantt.getStepElement(subStep.getUid())));

		return gantt;
	}

	private static Step createStep(String caption, String color, LocalDate start, LocalDate end) {
		Step step = new Step();
		step.setUid(UUID.randomUUID().toString()); // needed before Step#setParent
		step.setCaption(caption);
		step.setBackgroundColor(stepColor(color));
		step.setStartDate(start.atStartOfDay());
		step.setEndDate(end.atStartOfDay());
		return step;
	}

	private static Step createChildStep(Step parent, String caption, String color, LocalDate start, LocalDate end) {
		Step step = createStep(caption, color, start, end);
		step.setParent(parent);
		return step;
	}

	private static SubStep createSubStep(Step owner, String caption, String color, LocalDate start, LocalDate end) {
		SubStep subStep = new SubStep(owner);
		subStep.setCaption(caption);
		subStep.setBackgroundColor(stepColor(color));
		subStep.setStartDate(start.atStartOfDay());
		subStep.setEndDate(end.atStartOfDay());
		return subStep;
	}

	private static void addCaptionTooltip(Gantt gantt, GanttStep step, String description) {
		gantt.getStepElement(step.getUid())
				.addTooltip(description == null ? step.getCaption() : step.getCaption() + "\n" + description);
	}

	private ProgressBar createProgressBar(double initialProgress) {
		ProgressBar bar = new ProgressBar(0, 100);
		bar.setWidth("100%");
		bar.getStyle().setDisplay(Display.INLINE_BLOCK);
		bar.getStyle().setBottom("0");
		bar.getStyle().setPosition(Position.ABSOLUTE);
		bar.getStyle().setMargin("0");
		bar.setValue(initialProgress);
		return bar;
	}

	private void addDynamicBackgroundContextMenu(Gantt gantt) {
		gantt.addContextMenu((backgroundContextMenu, target) -> {
			Step targetStep = gantt.getStep(target.rowUid());
			int targetIndex = targetStep != null ? target.index() : gantt.getStepsList().size();

			backgroundContextMenu.removeAll();
			backgroundContextMenu.addItem("Add step at index " + targetIndex,
					e -> onHandleAddStepContextMenuAction(targetIndex, target.date()));
			if (targetStep == null) {
				return; // opened outside of the rows
			}
			backgroundContextMenu.addItem("Add sub-step for " + targetStep.getCaption(),
					e -> onHandleAddSubStepContextMenuAction(targetStep.getUid()));
			backgroundContextMenu.addComponent(new Hr());
			backgroundContextMenu.addItem("Remove step " + targetStep.getCaption(),
					e -> onHandleRemoveStepContextMenuAction(targetStep.getUid()));
			if (gantt.getCaptionTreeGrid() != null) {
				backgroundContextMenu.addComponent(new Hr());
				backgroundContextMenu.addItem("TreeGrid: Add new child step for " + targetStep.getCaption(),
						e -> onAddTreeGridChildStep(targetStep.getUid()));
			}
			backgroundContextMenu.addComponent(new Hr());
			backgroundContextMenu.addComponent(createLabelEditor(gantt.getStepElement(targetStep.getUid())));
			backgroundContextMenu.addComponent(createProgressEditor(gantt.getStepElement(targetStep.getUid())));
		});
	}
	
	private void onAddTreeGridChildStep(String targetStepUid) {
		Step parentStep = gantt.getStep(targetStepUid);
		Step childStep = createDefaultNewStep();
		childStep.setUid(UUID.randomUUID().toString()); // needed when adding to TreeData directly
		childStep.setCaption("Child Step "
				+ (gantt.getCaptionTreeGrid().getTreeData().getChildren(parentStep).size() + 1));
		childStep.setStartDate(parentStep.getStartDate());
		childStep.setEndDate(parentStep.getStartDate().plusDays(7));
		gantt.getCaptionTreeGrid().getTreeData().addItem(parentStep, childStep);
		gantt.getCaptionTreeGrid().getDataProvider().refreshAll();

		if(!gantt.getCaptionTreeGrid().isExpanded(parentStep)) {
			treeGrid.expand(parentStep);
		} else {
			// Gantt can't know what was added/removed in data provider, so we need to call
			// expand to trigger expand event listener in Gantt.
			gantt.expand(parentStep, false);
		}
	}

	private void addDynamicSubStepContextMenu(StepElement stepElement) {
		stepElement.addContextMenu((contextMenu, uid) -> {
			int targetIndex = gantt.indexOf(uid);
			Step targetStep = gantt.getSubStep(uid).getOwner();
			contextMenu.removeAll();
			contextMenu.addItem("Add step at index " + targetIndex,
					e -> onHandleAddStepContextMenuAction(targetIndex, stepElement.getStartDateTime()));
			contextMenu.addItem("Add sub-step for " + targetStep.getCaption(),
					e -> onHandleAddSubStepContextMenuAction(targetStep.getUid()));
			contextMenu.addComponent(new Hr());
			contextMenu.addItem("Remove step " + stepElement.getCaption(),
					e -> onHandleRemoveStepContextMenuAction(uid));
			contextMenu.addComponent(new Hr());
			contextMenu.addComponent(createLabelEditor(stepElement));
			contextMenu.addComponent(createProgressEditor(stepElement));
		});
	}
	
	private TextField createLabelEditor(StepElement stepElement) {
		var field = new TextField();
		field.setPlaceholder("Set label");
		field.setWidthFull();
		field.setValue(Optional.ofNullable(stepElement.getCaption()).orElse(""));
		field.setValueChangeMode(ValueChangeMode.EAGER);
		keepKeysFromContextMenu(field);
		field.addValueChangeListener(ev -> {
			GanttStep step = stepElement.getModel();
			step.setCaption(ev.getValue());
			gantt.refresh(step.getUid());
			// tooltip text starts with the caption
			stepElement.getTooltips().stream()
					.filter(tooltip -> tooltip.getText() != null && tooltip.getText().startsWith(ev.getOldValue()))
					.forEach(tooltip -> tooltip
							.setText(ev.getValue() + tooltip.getText().substring(ev.getOldValue().length())));
			if (step instanceof Step captionStep && gantt.getCaptionGrid() != null) {
				gantt.getCaptionGrid().getDataProvider().refreshItem(captionStep);
			}
		});
		return field;
	}

	/** Prevents the menu from handling typed keys as item search or navigation. */
	private static void keepKeysFromContextMenu(Component field) {
		field.getElement().executeJs("""
				this.addEventListener('keydown', e => {
					if (e.key !== 'Escape' && e.key !== 'Tab') {
						e.stopPropagation();
					}
				});
				""");
	}

	private IntegerField createProgressEditor(StepElement stepElement) {
		var field = new IntegerField();
		field.setWidthFull();
		field.getStyle().setMarginTop("4px");
		keepKeysFromContextMenu(field);
		field.setSuffixComponent(new Span("%"));
		field.setPlaceholder("Set progress");
		field.setStep(5);
		field.setStepButtonsVisible(true);
		field.setMin(0);
		field.setMax(100);
		// set initial value from first found progress bar component
		field.setValue(stepElement.getChildren()
				.filter(ProgressBar.class::isInstance).findFirst()
				.map(ProgressBar.class::cast).map(progressBar -> progressBar.getValue()).map(Double::intValue)
				.orElse(null));
		field.addValueChangeListener(ev -> {
			if (ev.getValue() > 0 && !stepElement.getChildren()
					.anyMatch(ProgressBar.class::isInstance)) {
				stepElement.add(createProgressBar(0));
			}
			// updates step's all progress bar components
			stepElement.getChildren()
					.filter(ProgressBar.class::isInstance).map(ProgressBar.class::cast)
					.forEach(progressBar -> {
						progressBar.setValue((ev.getValue()) % 101);
					});
		});
		return field;
	}

	private void onHandleRemoveStepContextMenuAction(String uid) {
		gantt.removeAnyStep(uid);
	}
	
	private void onHandleAddSubStepContextMenuAction(String uid) {
		var substep = createDefaultSubStep(uid);
		gantt.addSubStep(substep);
		addCaptionTooltip(gantt, substep, null);
		addDynamicSubStepContextMenu(gantt.getStepElement(substep.getUid()));
		
	}
	
	private void onHandleAddStepContextMenuAction(int index, LocalDateTime startDate) {
		var step = createDefaultNewStep();
		if(startDate != null) {
			step.setStartDate(startDate);
			step.setEndDate(startDate.plusDays(7));
		}
		gantt.addStep(index, step);
		addCaptionTooltip(gantt, step, null);
	}
	
	private void onGanttBackgroundClick(GanttClickEvent event) {
		if(Integer.valueOf(2).equals(event.getButton())) { // null when clicked with the keyboard
			Notification.show("Clicked with mouse 2 at index: " + event.getIndex());
		} else {
			Notification.show("Clicked at index: " + event.getIndex() + " at date " + event.getDate().format(DateTimeFormatter.ofPattern("M/d/yyyy HH:mm")));
		}
	}
	
	private void onGanttStepClick(StepClickEvent event) {
		Notification.show("Clicked step " + event.getAnyStep().getCaption());
	}
	
	private Div buildControlPanel() {
    	Div div = new Div();
    	div.setWidthFull();
    	
    	MenuBar menu = buildMenu();
    	HorizontalLayout tools = createTools();
    	div.add(menu, tools);
    	return div;
    }
    
    private HorizontalLayout createTools() {
    	HorizontalLayout tools = new HorizontalLayout();
    	tools.setDefaultVerticalComponentAlignment(Alignment.END); // keeps inputs in line even if a label wraps
    	tools.getStyle().setMarginTop("0.75rem");
    	Select<Resolution> resolutionField = new Select<Resolution>();
		resolutionField.setItems(Resolution.values());
    	resolutionField.setLabel("Resolution");
		resolutionField.setValue(gantt.getResolution());
		resolutionField.addValueChangeListener(event -> {
			gantt.setResolution(event.getValue());
			if(event.getValue() == Resolution.Hour) {
				gantt.setStartDateTime(startDateField.getValue().atTime(startTimeField.getValue()));
				gantt.setEndDateTime(endDateField.getValue().atTime(endTimeField.getValue()));
			} else {
				 gantt.setStartDate(startDateField.getValue());
				 gantt.setEndDate(endDateField.getValue());
			}
			setupToolsByResolution(event.getValue());
		});
    	
		startDateField = new DatePicker(gantt.getStartDate());
		startDateField.setLabel("Start Date");
		startDateField.addValueChangeListener(event -> gantt.setStartDate(event.getValue()));
    	
    	startTimeField = new TimePicker("Start Time", gantt.getStartDateTime().toLocalTime());
    	startTimeField.setWidth("8em");
    	startTimeField.addValueChangeListener(
				event -> gantt.setStartDateTime(startDateField.getValue().atTime(event.getValue())));
		
    	endDateField = new DatePicker(gantt.getEndDate());
    	endDateField.setLabel("End Date");
    	endDateField.addValueChangeListener(
				event -> gantt.setEndDate(event.getValue()));
		
		endTimeField = new TimePicker("End Time (inclusive)", gantt.getEndDateTime().toLocalTime());
		endTimeField.setWidth("11em");
		endTimeField.addValueChangeListener(
				event -> gantt.setEndDateTime(endDateField.getValue().atTime(event.getValue())));
		
		tools.add(resolutionField, startDateField, startTimeField, endDateField, endTimeField);

		ComboBox<String> timeZoneField = createTimeZoneField(gantt);
		timeZoneField.setVisible(false);
		ComboBox<Locale> localeField = createLocaleField(gantt);
		localeField.setVisible(false);
		Button showMoreButton = new Button("Show more...", event -> {
			timeZoneField.setVisible(true);
			localeField.setVisible(true);
			event.getSource().setVisible(false);
			timeZoneField.focus();
		});
		showMoreButton.addThemeVariants(ButtonVariant.TERTIARY);
		tools.add(timeZoneField, localeField, showMoreButton);
		
		setupToolsByResolution(gantt.getResolution());
		return tools;
    }

	private void setupToolsByResolution(Resolution value) {
		if(Resolution.Hour.equals(value)) {
			startTimeField.setVisible(true);
			endTimeField.setVisible(true);
		} else {
			startTimeField.setVisible(false);
			endTimeField.setVisible(false);
		}
	}
	
	private ComboBox<String> createTimeZoneField(Gantt gantt) {
		ComboBox<String> timeZoneField = new ComboBox<>("Timezone", getSupportedTimeZoneIds());
		timeZoneField.setWidth("350px");
		timeZoneField.setValue("Default");
		timeZoneField.setItemLabelGenerator(item -> {
			if ("Default".equals(item)) {
				return "Default (" + getDefaultTimeZone().getDisplayName(TextStyle.FULL, UI.getCurrent().getLocale())
						+ ")";
			}
			TimeZone tz = TimeZone.getTimeZone(item);
			return tz.getID() + " (raw offset " + (tz.getRawOffset() / 60000) + "m)";
		});
		timeZoneField.addValueChangeListener(e -> Optional.ofNullable(e.getValue()).ifPresent(zoneId -> {
			if ("Default".equals(zoneId)) {
				gantt.setTimeZone(TimeZone.getTimeZone(getDefaultTimeZone()));
			} else {
				gantt.setTimeZone(TimeZone.getTimeZone(ZoneId.of(zoneId)));
			}
		}));
		return timeZoneField;
	}

	private ComboBox<Locale> createLocaleField(Gantt gantt) {
		ComboBox<Locale> localeField = new ComboBox<>("Locale",
				Stream.of(Locale.getAvailableLocales()).collect(Collectors.toList()));
		localeField.setWidth("350px");
		localeField.setItemLabelGenerator((l) -> l.getDisplayName(UI.getCurrent().getLocale()));
		localeField.setValue(gantt.getLocale());
		localeField.addValueChangeListener(e -> Optional.ofNullable(e.getValue()).ifPresent(l -> gantt.setLocale(l)));
		return localeField;
	}

	private MenuBar buildMenu() {

		MenuBar menu = new MenuBar();
		MenuItem menuView = menu.addItem("View");
		MenuItem size = menuView.getSubMenu().addItem("Size");
		MenuItem size100x100 = size.getSubMenu().addItem(SizeOption.FULL_SIZE.getText());
		size100x100.setChecked(this.size == SizeOption.FULL_SIZE);
		size100x100.setCheckable(true);
		MenuItem size100xAuto = size.getSubMenu().addItem(SizeOption.FULL_WIDTH.getText());
		size100xAuto.setCheckable(true);
		size100xAuto.setChecked(this.size == SizeOption.FULL_WIDTH);
		MenuItem size50x100 = size.getSubMenu().addItem(SizeOption.HALF_WIDTH.getText());
		size50x100.setCheckable(true);
		size100x100.setChecked(this.size == SizeOption.HALF_WIDTH);
		MenuItem size100x50 = size.getSubMenu().addItem(SizeOption.HALF_HEIGHT.getText());
		size100x50.setCheckable(true);
		size100x100.setChecked(this.size == SizeOption.HALF_HEIGHT);
		
		size100x100.addClickListener(event -> {
			setSize(SizeOption.FULL_SIZE);
			event.getSource().setChecked(true);
			size100xAuto.setChecked(false);
			size100x50.setChecked(false);
			size50x100.setChecked(false);
		});
		size100xAuto.addClickListener(event -> {
			setSize(SizeOption.FULL_WIDTH);
			event.getSource().setChecked(true);
			size100x100.setChecked(false);
			size100x50.setChecked(false);
			size50x100.setChecked(false);
		});
		size50x100.addClickListener(event -> {
			setSize(SizeOption.HALF_WIDTH);
			event.getSource().setChecked(true);
			size100xAuto.setChecked(false);
			size100x100.setChecked(false);
			size100x50.setChecked(false);
		});
		size100x50.addClickListener(event -> {
			setSize(SizeOption.HALF_HEIGHT);
			event.getSource().setChecked(true);
			size100xAuto.setChecked(false);
			size100x100.setChecked(false);
			size50x100.setChecked(false);
		});
		
		MenuItem twelveHourClock = menuView.getSubMenu().addItem("Twelve hour clock");
		twelveHourClock.addClickListener(event -> {
			gantt.setTwelveHourClock(event.getSource().isChecked());
		});
		twelveHourClock.setCheckable(true);
		twelveHourClock.setChecked(gantt.isTwelveHourClock());

		MenuItem showYear = menuView.getSubMenu().addItem("Show year");
		showYear.addClickListener(event -> {
			gantt.setYearRowVisible(event.getSource().isChecked());
		});
		showYear.setCheckable(true);
		showYear.setChecked(gantt.isYearRowVisible());

		MenuItem showMonth = menuView.getSubMenu().addItem("Show month");
		showMonth.addClickListener(event -> {
			gantt.setMonthRowVisible(event.getSource().isChecked());
		});
		showMonth.setCheckable(true);
		showMonth.setChecked(gantt.isMonthRowVisible());

		MenuItem showCurrentTime = menuView.getSubMenu().addItem("Show current time");
		showCurrentTime.addClickListener(event -> {
			gantt.setCurrentTimeVisible(event.getSource().isChecked());
		});
		showCurrentTime.setCheckable(true);
		showCurrentTime.setChecked(gantt.isCurrentTimeVisible());

		MenuItem showHierarchyLines = menuView.getSubMenu().addItem("Show hierarchy lines");
		showHierarchyLines.addClickListener(event -> {
			gantt.setHierarchyLinesVisible(event.getSource().isChecked());
		});
		showHierarchyLines.setCheckable(true);
		showHierarchyLines.setChecked(gantt.isHierarchyLinesVisible());

		MenuItem stepCaptionOverflow = menuView.getSubMenu().addItem("Overflowing step captions");
		stepCaptionOverflow.addClickListener(event -> {
			gantt.setStepCaptionOverflow(event.getSource().isChecked());
		});
		stepCaptionOverflow.setCheckable(true);
		stepCaptionOverflow.setChecked(gantt.isStepCaptionOverflow());
		stepCaptionOverflow.setTooltipText("Checked: a caption that doesn't fit runs a bit past the end of its step. "
				+ "Unchecked: the caption is cut off at the step's end.");
		
		MenuItem showCaptionGrid = menuView.getSubMenu().addItem("Show Caption Grid");
		MenuItem showCaptionTreeGrid = menuView.getSubMenu().addItem("Show Caption TreeGrid");
		showCaptionGrid.addClickListener(event -> {
			if(treeGrid != null) {
				rememberHierarchy();
				treeGrid.removeFromParent();
				treeGrid = null;
				showCaptionTreeGrid.setChecked(false);
			}
			if(event.getSource().isChecked()) {
				buildCaptionGrid();
				scrollWrapper.addComponentAsFirst(grid);
			} else {
				gantt.removeCaptionGrid();
				scrollWrapper.remove(grid);
				grid = null;
			}
			setSize(this.size);
		});
		showCaptionGrid.setCheckable(true);
		showCaptionGrid.setChecked(grid != null && grid.isVisible());

		showCaptionTreeGrid.addClickListener(event -> {
			if(grid != null) {
				grid.removeFromParent();
				grid = null;
				showCaptionGrid.setChecked(false);
			}
			if(event.getSource().isChecked()) {
				restoreHierarchy();
				buildCaptionTreeGrid();
				scrollWrapper.addComponentAsFirst(treeGrid);
			} else {
				rememberHierarchy();
				gantt.removeCaptionGrid();
				scrollWrapper.remove(treeGrid);
				treeGrid = null;
			}
			setSize(this.size);
		});
		showCaptionTreeGrid.setCheckable(true);
		showCaptionTreeGrid.setChecked(treeGrid != null && treeGrid.isVisible());

		MenuItem menuEdit = menu.addItem("Edit");
		
		MenuItem movableSteps = menuEdit.getSubMenu().addItem("Movable steps");
		movableSteps.addClickListener(event -> {
			gantt.setMovableSteps(event.getSource().isChecked());
		});
		movableSteps.setCheckable(true);
		movableSteps.setChecked(gantt.isMovableSteps());
		
		MenuItem resizableSteps = menuEdit.getSubMenu().addItem("Resizable steps");
		resizableSteps.addClickListener(event -> {
			gantt.setResizableSteps(event.getSource().isChecked());
		});
		resizableSteps.setCheckable(true);
		resizableSteps.setChecked(gantt.isResizableSteps());
		
		MenuItem movableStepsBetweenRows = menuEdit.getSubMenu().addItem("Movable steps between rows");
		movableStepsBetweenRows.addClickListener(event -> {
			gantt.setMovableStepsBetweenRows(event.getSource().isChecked());
		});
		movableStepsBetweenRows.setCheckable(true);
		movableStepsBetweenRows.setChecked(gantt.isMovableStepsBetweenRows());

		MenuItem liveRowReordering = menuEdit.getSubMenu().addItem("Live row reordering");
		liveRowReordering.addClickListener(event -> {
			gantt.setLiveRowReordering(event.getSource().isChecked());
		});
		liveRowReordering.setCheckable(true);
		liveRowReordering.setChecked(gantt.isLiveRowReordering());

		MenuItem snapToResolution = menuEdit.getSubMenu().addItem("Snap steps to resolution");
		MenuItem snapOffset = menuEdit.getSubMenu().addItem("Snap offset");
		MenuItem snapToDays = menuEdit.getSubMenu().addItem("Snap to days in Month and Year resolution");
		snapToResolution.addClickListener(event -> {
			gantt.setSnapToResolution(event.getSource().isChecked());
			snapOffset.setEnabled(event.getSource().isChecked());
			snapToDays.setEnabled(event.getSource().isChecked());
		});
		snapToResolution.setCheckable(true);
		snapToResolution.setChecked(gantt.isSnapToResolution());
		snapOffset.setEnabled(gantt.isSnapToResolution());
		buildSnapOffsetMenu(snapOffset);
		snapToDays.addClickListener(event -> {
			gantt.setSnapFunction(event.getSource().isChecked() ? SNAP_TO_DAYS : null);
		});
		snapToDays.setCheckable(true);
		snapToDays.setChecked(gantt.getSnapFunction() != null);
		snapToDays.setEnabled(gantt.isSnapToResolution());

		MenuItem fitOwnerStepToSubSteps = menuEdit.getSubMenu().addItem("Fit step to its sub-steps");
		fitOwnerStepToSubSteps.addClickListener(event -> {
			gantt.setExtendOwnerStepOnly(!event.getSource().isChecked());
		});
		fitOwnerStepToSubSteps.setCheckable(true);
		fitOwnerStepToSubSteps.setChecked(!gantt.isExtendOwnerStepOnly());
		fitOwnerStepToSubSteps.setTooltipText("Checked: moving a sub-step resizes its step to start at the "
				+ "earliest sub-step and end at the latest one, so the step can also shrink. "
				+ "Unchecked: the step only grows when a sub-step is moved outside of it.");

		MenuItem keyboardNavigation = menuEdit.getSubMenu().addItem("Keyboard navigation");
		keyboardNavigation.addClickListener(event -> {
			gantt.setKeyboardNavigation(event.getSource().isChecked());
		});
		keyboardNavigation.setCheckable(true);
		keyboardNavigation.setChecked(gantt.isKeyboardNavigation());

		MenuItem menuAdd = menu.addItem("Add new Step");
		menuAdd.addClickListener(event -> insertNewStep());

		buildThemeMenu(menu);

		return menu;
	}

	/**
	 * Example offsets for the snapping points, each useful in a different
	 * resolution.
	 */
	private void buildSnapOffsetMenu(MenuItem snapOffset) {
		List<MenuItem> offsetItems = new ArrayList<>();
		for (SnapOffsetOption option : List.of(
				new SnapOffsetOption("None", Duration.ZERO),
				new SnapOffsetOption("+30 minutes (Hour)", Duration.ofMinutes(30)),
				new SnapOffsetOption("+8 hours (Day)", Duration.ofHours(8)),
				new SnapOffsetOption("+1 day (Week)", Duration.ofDays(1)),
				new SnapOffsetOption("-1 day (Month)", Duration.ofDays(-1)))) {
			MenuItem item = snapOffset.getSubMenu().addItem(option.text());
			item.setCheckable(true);
			item.setChecked(option.offset().equals(gantt.getSnapOffset()));
			item.addClickListener(event -> {
				gantt.setSnapOffset(option.offset());
				offsetItems.forEach(other -> other.setChecked(other == item));
			});
			offsetItems.add(item);
		}
	}

	private record SnapOffsetOption(String text, Duration offset) {
	}

	/**
	 * Custom snapping function body for {@link Gantt#setSnapFunction(String)}:
	 * snaps to the nearest midnight in the gantt's time zone in the Month (4)
	 * and Year (5) resolutions, and uses the default snapping in other
	 * resolutions.
	 */
	private static final String SNAP_TO_DAYS = """
			if (context.resolution !== 4 && context.resolution !== 5) {
			  return context.snap(date);
			}
			const parts = new Intl.DateTimeFormat('en-US', { timeZone: context.zone, hourCycle: 'h23',
			    hour: 'numeric', minute: 'numeric', second: 'numeric' }).formatToParts(date);
			const part = type => Number(parts.find(p => p.type === type).value);
			const sinceMidnight = ((part('hour') * 60 + part('minute')) * 60 + part('second')) * 1000
			    + date.getMilliseconds();
			const midnight = date.getTime() - sinceMidnight;
			return new Date(sinceMidnight < 12 * 3600 * 1000 ? midnight : midnight + 24 * 3600 * 1000);
			""";

	private void buildThemeMenu(MenuBar menu) {
		MenuItem menuTheme = menu.addItem("Theme");
		List<MenuItem> themeItems = new ArrayList<>();
		for (DemoTheme theme : DemoTheme.values()) {
			MenuItem item = menuTheme.getSubMenu().addItem(theme.getText());
			item.setCheckable(true);
			item.setChecked(theme == getSelectedTheme());
			item.addClickListener(event -> {
				VaadinSession.getCurrent().setAttribute(DemoTheme.class, theme);
				applyTheme(theme);
				themeItems.forEach(other -> other.setChecked(other == item));
			});
			themeItems.add(item);
		}
		menuTheme.getSubMenu().addSeparator();

		MenuItem system = menuTheme.getSubMenu().addItem("Browser preference");
		MenuItem light = menuTheme.getSubMenu().addItem("Light");
		MenuItem dark = menuTheme.getSubMenu().addItem("Dark");
		List<MenuItem> items = List.of(system, light, dark);
		List<ColorScheme.Value> schemes = List.of(ColorScheme.Value.LIGHT_DARK, ColorScheme.Value.LIGHT,
				ColorScheme.Value.DARK);
		ColorScheme.Value current = UI.getCurrent().getPage().getColorScheme();
		for (int i = 0; i < items.size(); i++) {
			MenuItem item = items.get(i);
			ColorScheme.Value scheme = schemes.get(i);
			item.setCheckable(true);
			item.setChecked(scheme == current);
			item.addClickListener(event -> {
				UI.getCurrent().getPage().setColorScheme(scheme);
				items.forEach(other -> other.setChecked(other == item));
			});
		}
	}

	private DemoTheme getSelectedTheme() {
		DemoTheme theme = VaadinSession.getCurrent().getAttribute(DemoTheme.class);
		return theme != null ? theme : DemoTheme.AURA;
	}

	/**
	 * Replaces the theme style sheet. styles.css is added again after the theme,
	 * so that the theme is always loaded first.
	 */
	private void applyTheme(DemoTheme theme) {
		if (themeStyleSheet != null) {
			themeStyleSheet.remove();
		}
		if (demoStyleSheet != null) {
			demoStyleSheet.remove();
		}
		var page = UI.getCurrent().getPage();
		themeStyleSheet = page.addStyleSheet(theme.getStyleSheet());
		demoStyleSheet = page.addStyleSheet("styles.css");
	}

	private void setSize(SizeOption newSize) {
		this.size = newSize;
		// Grid and gantt fill the wrapper, which is sized so that its frame fits them.
		scrollWrapper.setWidth(size == SizeOption.HALF_WIDTH ? "50%" : "100%");
		gantt.setWidth("80%");
		setCaptionGridWidth("20%");
		switch (size) {
		case FULL_SIZE:
		case HALF_WIDTH:
			setSizeFull();
			scrollWrapper.setHeight(null);
			gantt.setHeight("100%");
			setCaptionGridHeight("100%");
			setFlexGrow(1, scrollWrapper);
			break;
		case FULL_WIDTH:
			setWidthFull();
			setHeight(null);
			scrollWrapper.setHeight(null);
			gantt.setHeight(null);
			setCaptionGridHeight(null);
			if(grid != null) {
				grid.setAllRowsVisible(true);
			}
			if(treeGrid != null) {
				treeGrid.setAllRowsVisible(true);
			}
			setFlexGrow(0, scrollWrapper);
			break;
		case HALF_HEIGHT:
			setSizeFull();
			scrollWrapper.setHeight("50%");
			gantt.setHeight("100%");
			setCaptionGridHeight("100%");
			setFlexGrow(0, scrollWrapper);
			break;
		}
	}

	private void setCaptionGridWidth(String width) {
		if(grid != null) {
			grid.setWidth(width);
		}
		if(treeGrid != null) {
			treeGrid.setWidth(width);
		}
	}

	private void setCaptionGridHeight(String height) {
		if(grid != null) {
			grid.setHeight(height);
		}
		if(treeGrid != null) {
			treeGrid.setHeight(height);
		}
	}
	
	private ZoneId getDefaultTimeZone() {
		ZoneId zone = ZoneId.systemDefault();
		return zone;
	}

	private List<String> getSupportedTimeZoneIds() {
		List<String> items = new ArrayList<>();
		items.add("Default");
		items.addAll(Arrays.asList(TimeZone.getAvailableIDs()));
		return items;
	}
	
	private void insertNewStep() {
		// Place the new step near the start of the visible part of the timeline,
		// or near the range start if the timeline isn't rendered yet.
		gantt.fetchVisibleRange(visibleRange -> {
			var step = visibleRange != null ? createDefaultNewStep(visibleRange.start()) : createDefaultNewStep();
			gantt.addStep(step);
			addCaptionTooltip(gantt, step, null);
		});
	}

	private Step createDefaultNewStep() {
		return createDefaultNewStep(gantt.getStartDateTime());
	}

	/**
	 * Creates a new step starting a bit after the given date and time, so the
	 * step isn't drawn at the very edge. Uses whole hours in Hour resolution
	 * and whole days otherwise.
	 */
	private Step createDefaultNewStep(LocalDateTime near) {
		Step step = new Step();
		step.setCaption("New Step " + ++stepCounter);
		step.setBackgroundColor(randomStepColor());
		LocalDateTime startOfDay = near.truncatedTo(ChronoUnit.DAYS);
		switch (gantt.getResolution()) {
		case Hour:
			step.setStartDate(near.truncatedTo(ChronoUnit.HOURS).plusHours(1));
			step.setEndDate(step.getStartDate().plusHours(4));
			break;
		case Week:
			step.setStartDate(startOfDay.plusWeeks(1));
			step.setEndDate(step.getStartDate().plusWeeks(4));
			break;
		default:
			step.setStartDate(startOfDay.plusDays(1));
			step.setEndDate(step.getStartDate().plusDays(7));
			break;
		}
		return step;
	}

	/**
	 * Returns a CSS variable reference to a demo step color. Colors are defined
	 * in the theme's styles.css with light-dark(), so they adapt to the active
	 * color scheme.
	 */
	private static String stepColor(String name) {
		return "var(--demo-step-color-" + name + ")";
	}

	private static String randomStepColor() {
		return stepColor(STEP_COLORS.get(RANDOM.nextInt(STEP_COLORS.size())));
	}

	private SubStep createDefaultSubStep(String ownerUid) {
		var owner = gantt.getStep(ownerUid);
		SubStep substep = new SubStep(owner);
		substep.setCaption("New Sub Step");
		substep.setBackgroundColor(randomStepColor());
		if(gantt.getSubStepElements(ownerUid).count() == 0) {
			substep.setStartDate(owner.getStartDate());
			substep.setEndDate(owner.getEndDate());
		} else {
			substep.setStartDate(owner.getEndDate());
			substep.setEndDate(owner.getEndDate().plusDays(7));
			owner.setEndDate(substep.getEndDate());
			gantt.refresh(ownerUid);
		}
		return substep;
	}
	
	enum SizeOption {
		FULL_SIZE("Width 100%, height 100%"),
		FULL_WIDTH("Width 100%, height auto"),
		HALF_WIDTH("Width 50%, height 100%"),
		HALF_HEIGHT("Width 100%, height 50%");
		
		private String text;
		private SizeOption(String text) {
			this.text = text;
		}

		public String getText() {
			return text;
		}
	}

	enum DemoTheme {
		AURA("Aura", Aura.STYLESHEET),
		LUMO("Lumo", Lumo.STYLESHEET);

		private final String text;
		private final String styleSheet;

		private DemoTheme(String text, String styleSheet) {
			this.text = text;
			this.styleSheet = styleSheet;
		}

		public String getText() {
			return text;
		}

		public String getStyleSheet() {
			return styleSheet;
		}
	}
}
