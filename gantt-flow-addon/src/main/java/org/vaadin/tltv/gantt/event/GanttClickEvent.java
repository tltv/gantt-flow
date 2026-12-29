package org.vaadin.tltv.gantt.event;

import java.time.LocalDateTime;

import org.vaadin.tltv.gantt.Gantt;
import org.vaadin.tltv.gantt.util.GanttUtil;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;

@DomEvent("ganttBackgroundClick")
public class GanttClickEvent extends ComponentEvent<Gantt> {

	private final Integer index;
	private final String rowUid;
	private final Integer button;
	private final LocalDateTime date;
	
	/**
	 * Creates an event without the clicked row's UID, {@link #getRowUid()} returns
	 * null.
	 */
	@NotForDomEvents
	public GanttClickEvent(Gantt source, boolean fromClient, Integer index, String date, Integer button) {
		this(source, fromClient, index, null, date, button);
	}

	public GanttClickEvent(Gantt source, boolean fromClient, 
			@EventData("event.detail.index") Integer index,
			@EventData("event.detail.rowUid") String rowUid,
			@EventData("event.detail.date") String date,
			@EventData("event.detail.event.button") Integer button) {
		super(source, fromClient);
		this.index = index;
		this.rowUid = rowUid;
		this.button = button;
		this.date = GanttUtil.parseLocalDateTime(date);
	}

	/** Returns zero based index of the clicked row, or null below the rows. */
	public Integer getIndex() {
		return index;
	}

	/** Returns UID of the clicked row's step, or null below the rows. */
	public String getRowUid() {
		return rowUid;
	}

	/** Returns the mouse button, or null when clicked with the keyboard. */
	public Integer getButton() {
		return button;
	}
	
	public LocalDateTime getDate() {
		return date;
	}
}
