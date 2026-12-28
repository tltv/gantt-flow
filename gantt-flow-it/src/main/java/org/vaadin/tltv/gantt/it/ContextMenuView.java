package org.vaadin.tltv.gantt.it;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.atomic.AtomicInteger;

import org.vaadin.tltv.gantt.Gantt;
import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.model.Resolution;
import org.vaadin.tltv.gantt.model.Step;
import org.vaadin.tltv.gantt.model.SubStep;

import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.router.Route;

/**
 * Gantt with a context menu and a caption TreeGrid. Step "a1" is a child of "a",
 * and step "b" has a sub step. The content scrolls in both directions. The menu
 * has the target as its only item, and clicking it adds a child for the target
 * row's step. Step "a" has a context menu of its own, which counts its openings.
 */
@Route("context-menu")
public class ContextMenuView extends VerticalLayout {

	private static final LocalDateTime START = LocalDateTime.of(2026, 1, 5, 0, 0);

	public ContextMenuView() {
		Gantt gantt = new Gantt();
		gantt.setId("gantt");
		gantt.setResolution(Resolution.Day);
		gantt.setLocale(Locale.US);
		gantt.setTimeZone(TimeZone.getTimeZone("UTC"));
		gantt.setStartDate(LocalDate.of(2026, 1, 1));
		gantt.setEndDate(LocalDate.of(2026, 6, 30));
		gantt.setWidth("700px");
		gantt.setHeight("300px");

		Step a = init(new Step(), "a", 7);
		Step a1 = init(new Step(), "a1", 7);
		a1.setParent(a);
		Step b = init(new Step(), "b", 7);
		gantt.addSteps(List.of(a, a1, b));
		gantt.addSubStep(init(new SubStep(b), "sub", 2));

		TreeGrid<Step> grid = gantt.buildCaptionTreeGrid("Caption");
		grid.setWidth("200px");

		Span child = new Span();
		child.setId("child");
		gantt.addContextMenu((menu, target) -> {
			menu.removeAll();
			menu.addItem("%s %s %s %s".formatted(target.index(), target.rowUid(), target.uid(),
					target.date() == null ? null : target.date().toLocalDate()), e -> {
						Step step = init(new Step(), "new", 7);
						Step parent = gantt.getStep(target.rowUid());
						grid.getTreeData().addItem(parent, step);
						grid.getDataProvider().refreshAll();
						grid.expand(parent);
						child.setText(gantt.getStep("new").getParent().getUid());
					});
		});
		AtomicInteger openings = new AtomicInteger();
		gantt.getStepElement("a").addContextMenu((menu, uid) -> {
			menu.removeAll();
			menu.addItem("own menu " + openings.incrementAndGet());
		});
		add(child, new HorizontalLayout(grid, gantt));
	}

	private static <T extends GanttStep> T init(T step, String uid, int days) {
		step.setUid(uid);
		step.setCaption(uid);
		step.setStartDate(START);
		step.setEndDate(START.plusDays(days));
		return step;
	}
}
