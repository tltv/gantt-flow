package org.vaadin.tltv.gantt.event;

import java.time.LocalDateTime;

import org.vaadin.tltv.gantt.Gantt;
import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.util.GanttUtil;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;

@DomEvent("ganttStepMove")
public class StepMoveEvent extends ComponentEvent<Gantt> {

	private final String uid;
	private final String newUid;
	private final boolean newParentDecided;
	private final String newParentUid;
	private final LocalDateTime start;
	private final LocalDateTime end;
	
	/**
	 * Creates an event without a new parent decided by the client, see
	 * {@link #isNewParentDecided()}.
	 */
	// Flow ignores this constructor for DOM events because its parameters have
	// no @EventData. Don't annotate them: Flow fails with more than one
	// constructor annotated with @EventData.
	public StepMoveEvent(Gantt source, boolean fromClient, String uid, String newUid, String start, String end) {
		this(source, fromClient, uid, newUid, start, end, false, null);
	}

	public StepMoveEvent(Gantt source, boolean fromClient, 
			@EventData("event.detail.uid") String uid,
			@EventData("event.detail.newUid") String newUid,
			@EventData("event.detail.start") String start,
			@EventData("event.detail.end") String end,
			@EventData("'newParentUid' in event.detail") boolean newParentDecided,
			@EventData("event.detail.newParentUid") String newParentUid) {
		super(source, fromClient);
		this.uid = uid;
		this.newUid = newUid;
		this.newParentDecided = newParentDecided;
		this.newParentUid = newParentUid;
		this.start = GanttUtil.parseLocalDateTime(start);
		this.end = GanttUtil.parseLocalDateTime(end);
	}

	/**
	 * Return moved step or sub step.
	 * 
	 * @return {@link GanttStep}
	 */
	public GanttStep getAnyStep() {
		return getSource().getAnyStep(uid);
	}
	
	public LocalDateTime getStart() {
		return start;
	}
	
	public LocalDateTime getEnd() {
		return end;
	}
	
	public String getNewUid() {
		return newUid;
	}

	/**
	 * Whether the client decided the new parent of the moved step, see
	 * {@link #getNewParentUid()}. Only with {@link Gantt#setLiveRowReordering(boolean)}.
	 */
	public boolean isNewParentDecided() {
		return newParentDecided;
	}

	/**
	 * Uid of the parent step that the moved step gets (see
	 * {@link org.vaadin.tltv.gantt.model.Step#getParent()}), as shown while
	 * dragging. <code>null</code> for a root step, or when
	 * {@link #isNewParentDecided()} is <code>false</code>.
	 */
	public String getNewParentUid() {
		return newParentUid;
	}
}
