package org.vaadin.tltv.gantt.event;

import java.time.LocalDateTime;

import org.vaadin.tltv.gantt.Gantt;
import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.util.GanttUtil;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;

@DomEvent("ganttStepClick")
public class StepClickEvent extends ComponentEvent<Gantt> {

	private final String uid;
	private final LocalDateTime date;
	
	/**
	 * Creates an event without the clicked date, {@link #getDate()} returns null.
	 */
	@NotForDomEvents
	public StepClickEvent(Gantt source, boolean fromClient, String uid) {
		this(source, fromClient, uid, null);
	}

	public StepClickEvent(Gantt source, boolean fromClient, @EventData("event.detail.uid") String uid,
			@EventData("event.detail.date") String date) {
		super(source, fromClient);
		this.uid = uid;
		this.date = date == null ? null : GanttUtil.parseLocalDateTime(date);
	}

	public GanttStep getAnyStep() {
		return getSource().getAnyStep(uid);
	}
	
	public int getIndex() {
		return getSource().indexOf(uid);
	}

	/**
	 * Returns the clicked date and time, not the start of the step. Null only when
	 * the event was created without a date.
	 */
	public LocalDateTime getDate() {
		return date;
	}
	
}
