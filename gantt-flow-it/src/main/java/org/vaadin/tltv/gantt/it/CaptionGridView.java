package org.vaadin.tltv.gantt.it;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Locale;
import java.util.TimeZone;
import java.util.UUID;

import org.vaadin.tltv.gantt.Gantt;
import org.vaadin.tltv.gantt.model.Resolution;
import org.vaadin.tltv.gantt.model.Step;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.theme.aura.Aura;
import com.vaadin.flow.theme.lumo.Lumo;

/**
 * Gantt with a caption grid for the integration tests. Fixed data, configured
 * with query parameters:
 * <ul>
 * <li>{@code grid=grid|tree} caption Grid (default) or TreeGrid. TreeGrid has
 * two collapsed child steps under the first step.</li>
 * <li>{@code size=auto|full} height by the content (default, grid shows all
 * rows) or full window height (grid and gantt scroll).</li>
 * <li>{@code steps=n} number of steps, default 20.</li>
 * </ul>
 * Buttons switch the theme between Aura and Lumo, rebuild the caption grid, and
 * detach and attach the gantt or the caption grid, and set the snap function.
 */
@Route("caption-grid")
public class CaptionGridView extends VerticalLayout implements BeforeEnterObserver {

	static final LocalDate START = LocalDate.of(2026, 1, 1);

	private final Gantt gantt = new Gantt();
	private final FlexLayout wrapper = new FlexLayout();
	private Grid<Step> grid;
	private boolean tree;
	private boolean fullSize;
	private boolean lumo;
	private Registration themeStyleSheet;

	public CaptionGridView() {
		setPadding(false);
		setSpacing(false);
		applyTheme();

		gantt.setId("gantt");
		gantt.setResolution(Resolution.Day);
		gantt.setLocale(Locale.US);
		gantt.setTimeZone(TimeZone.getTimeZone("UTC"));
		gantt.setStartDate(START);
		gantt.setEndDate(START.plusDays(120));
		gantt.setWidth("70%");

		Button switchTheme = new Button("Switch theme", event -> {
			lumo = !lumo;
			applyTheme();
		});
		switchTheme.setId("switch-theme");
		Button rebuildGrid = new Button("Rebuild caption grid", event -> {
			wrapper.remove(grid);
			gantt.removeCaptionGrid();
			buildCaptionGrid();
		});
		rebuildGrid.setId("rebuild-grid");
		Button toggleGantt = new Button("Detach/attach gantt", event -> {
			if (gantt.isAttached()) {
				wrapper.remove(gantt);
			} else {
				wrapper.add(gantt);
			}
		});
		toggleGantt.setId("toggle-gantt");
		Button toggleGrid = new Button("Detach/attach caption grid", event -> {
			if (grid.isAttached()) {
				wrapper.remove(grid);
			} else {
				wrapper.addComponentAsFirst(grid);
			}
		});
		toggleGrid.setId("toggle-caption-grid");
		Button snapToQuarters = new Button("Snap to 15 minutes", event -> gantt.setSnapJsFunction(
				JsFunction.of("return new Date(Math.round(date.getTime() / $0) * $0);", Duration.ofMinutes(15).toMillis())));
		snapToQuarters.setId("snap-js-function");
		Button snapToDefault = new Button("Default start snap", event -> gantt
				.setSnapFunction("return context.edge === 'start' ? context.snap(date) : date;"));
		snapToDefault.setId("snap-string");
		Button clearSnap = new Button("Clear snap function", event -> gantt.setSnapJsFunction(null));
		clearSnap.setId("snap-clear");

		wrapper.setWidthFull();
		wrapper.setMinHeight("0");
		add(new HorizontalLayout(switchTheme, rebuildGrid, toggleGantt, toggleGrid, snapToQuarters,
				snapToDefault, clearSnap), wrapper);
	}

	@Override
	public void beforeEnter(BeforeEnterEvent event) {
		QueryParameters params = event.getLocation().getQueryParameters();
		tree = "tree".equals(params.getSingleParameter("grid").orElse("grid"));
		fullSize = "full".equals(params.getSingleParameter("size").orElse("auto"));
		int steps = params.getSingleParameter("steps").map(Integer::parseInt).orElse(20);

		for (int i = 0; i < steps; i++) {
			gantt.addStep(createStep("Step " + (i + 1), START.plusDays(2 + i * 3), 5));
		}
		buildCaptionGrid();

		if (fullSize) {
			setSizeFull();
			gantt.setHeight("100%");
			setFlexGrow(1, wrapper);
		} else {
			setWidthFull();
		}
	}

	private void buildCaptionGrid() {
		if (tree) {
			TreeGrid<Step> treeGrid = gantt.buildCaptionTreeGrid("Caption");
			Step parent = gantt.getStepsList().get(0);
			treeGrid.getTreeData().addItem(parent, createChildStep("Step 1.1", parent, 0));
			treeGrid.getTreeData().addItem(parent, createChildStep("Step 1.2", parent, 2));
			treeGrid.getDataProvider().refreshAll();
			grid = treeGrid;
		} else {
			grid = gantt.buildCaptionGrid("Caption");
		}
		grid.setId("caption-grid");
		grid.setWidth("30%");
		if (fullSize) {
			grid.setHeight("100%");
		} else {
			grid.setAllRowsVisible(true);
		}
		wrapper.addComponentAsFirst(grid);
		if (wrapper.getComponentCount() == 1) {
			wrapper.add(gantt);
		}
	}

	private Step createChildStep(String caption, Step parent, int offsetDays) {
		Step child = createStep(caption, parent.getStartDate().toLocalDate().plusDays(offsetDays), 2);
		// Needed when adding to TreeData directly
		child.setUid(UUID.randomUUID().toString());
		return child;
	}

	private static Step createStep(String caption, LocalDate start, int days) {
		Step step = new Step();
		step.setCaption(caption);
		step.setStartDate(start.atStartOfDay());
		step.setEndDate(start.plusDays(days).atStartOfDay());
		return step;
	}

	private void applyTheme() {
		if (themeStyleSheet != null) {
			themeStyleSheet.remove();
		}
		themeStyleSheet = UI.getCurrent().getPage().addStyleSheet(lumo ? Lumo.STYLESHEET : Aura.STYLESHEET);
		getElement().setAttribute("data-theme", lumo ? "lumo" : "aura");
	}
}
