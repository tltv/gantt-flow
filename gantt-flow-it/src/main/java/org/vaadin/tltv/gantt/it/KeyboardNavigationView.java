package org.vaadin.tltv.gantt.it;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.TimeZone;

import org.vaadin.tltv.gantt.Gantt;
import org.vaadin.tltv.gantt.model.KeyboardAction;
import org.vaadin.tltv.gantt.model.Resolution;
import org.vaadin.tltv.gantt.model.Step;

import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

/**
 * Gantt with steps "a" and "b" and keyboard navigation. A step is clicked with
 * F2 instead of Space until the keys are reset. The last event is shown in
 * {@code #event}.
 */
@Route("keyboard-navigation")
public class KeyboardNavigationView extends VerticalLayout {

	public KeyboardNavigationView() {
		Gantt gantt = new Gantt();
		gantt.setId("gantt");
		gantt.setResolution(Resolution.Day);
		gantt.setLocale(Locale.US);
		gantt.setTimeZone(TimeZone.getTimeZone("UTC"));
		gantt.setStartDate(LocalDate.of(2026, 1, 1));
		gantt.setEndDate(LocalDate.of(2026, 2, 1));
		gantt.setWidth("900px");
		gantt.setSnapToResolution(true);
		gantt.setKeyboardNavigation(true);
		gantt.setKeys(KeyboardAction.STEP_CLICK, "F2");
		gantt.addSteps(createStep("a"), createStep("b"));

		Span event = new Span();
		event.setId("event");
		gantt.addGanttClickListener(e -> event.setText("background %s %s".formatted(e.getRowUid(), e.getButton())));
		gantt.addStepClickListener(e -> event.setText("click " + e.getAnyStep().getUid()));
		gantt.addStepMoveListener(e -> event.setText("move %s %s %s".formatted(e.getAnyStep().getUid(),
				e.getStart().toLocalDate(), gantt.getStepsList().stream().map(Step::getUid).toList())));
		gantt.addStepResizeListener(e -> event
				.setText("resize %s %s".formatted(e.getAnyStep().getUid(), e.getEnd().toLocalDate())));

		NativeButton reset = new NativeButton("Reset keys", e -> gantt.resetKeys());
		reset.setId("reset");
		NativeButton disable = new NativeButton("Disable", e -> gantt.setKeyboardNavigation(false));
		disable.setId("disable");
		add(event, reset, disable, gantt);
	}

	private static Step createStep(String uid) {
		Step step = new Step();
		step.setUid(uid);
		step.setCaption(uid);
		step.setStartDate(LocalDateTime.of(2026, 1, 5, 0, 0));
		step.setEndDate(LocalDateTime.of(2026, 1, 12, 0, 0));
		return step;
	}
}
