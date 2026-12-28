package org.vaadin.tltv.gantt.it;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.stream.Collectors;

import org.vaadin.tltv.gantt.Gantt;
import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.model.Resolution;
import org.vaadin.tltv.gantt.model.Step;
import org.vaadin.tltv.gantt.model.SubStep;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;

/**
 * Gantt with a step hierarchy for testing moves between rows. The parent of a
 * step is told by its uid: "a1" is a child of "a". Step "a1" has a sub step.
 * With query parameter {@code grid=tree} there is a caption TreeGrid with all
 * rows expanded. The number of moves and the order of the steps in the server
 * are shown in {@code #order}, like "1:a,b,c".
 */
@Route("step-move")
public class StepMoveView extends VerticalLayout implements BeforeEnterObserver {

	private static final LocalDateTime START = LocalDateTime.of(2026, 1, 5, 0, 0);

	private final Gantt gantt = new Gantt();
	private final Span order = new Span();
	private int moves;

	@Override
	public void beforeEnter(BeforeEnterEvent event) {
		gantt.setId("gantt");
		gantt.setResolution(Resolution.Day);
		gantt.setLocale(Locale.US);
		gantt.setTimeZone(TimeZone.getTimeZone("UTC"));
		gantt.setStartDate(LocalDate.of(2026, 1, 1));
		gantt.setEndDate(LocalDate.of(2026, 2, 1));
		gantt.setWidth("900px");
		gantt.setMovableStepsBetweenRows(true);
		addSteps();

		HorizontalLayout content = new HorizontalLayout();
		if ("tree".equals(event.getLocation().getQueryParameters().getSingleParameter("grid").orElse(""))) {
			TreeGrid<Step> grid = gantt.buildCaptionTreeGrid("Caption");
			grid.setWidth("200px");
			grid.setAllRowsVisible(true);
			grid.expandRecursively(grid.getTreeData().getRootItems(), 2);
			content.add(grid);
		}
		content.add(gantt);

		order.setId("order");
		updateOrder();
		gantt.addStepMoveListener(e -> {
			moves++;
			updateOrder();
		});
		add(order, content);
	}

	private void addSteps() {
		Map<String, Step> steps = new LinkedHashMap<>();
		for (String uid : List.of("a", "a1", "a1x", "a2", "b", "c", "c1", "c2", "d")) {
			Step step = init(new Step(), uid, 7);
			step.setParent(steps.get(uid.substring(0, uid.length() - 1)));
			steps.put(uid, step);
		}
		gantt.addSteps(steps.values());
		gantt.addSubStep(init(new SubStep(steps.get("a1")), "sub", 2));
	}

	private static <T extends GanttStep> T init(T step, String uid, int days) {
		step.setUid(uid);
		step.setCaption(uid);
		step.setStartDate(START);
		step.setEndDate(START.plusDays(days));
		return step;
	}

	private void updateOrder() {
		order.setText(moves + ":" + gantt.getSteps().map(Step::getUid).collect(Collectors.joining(",")));
	}
}
