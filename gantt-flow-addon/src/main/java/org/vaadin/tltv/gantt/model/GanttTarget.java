package org.vaadin.tltv.gantt.model;

import java.io.Serializable;
import java.time.LocalDateTime;

import org.vaadin.tltv.gantt.Gantt;

/**
 * What is at a point of the {@link Gantt} content, e.g. where a context menu was
 * opened. All values are <code>null</code> when the point is outside of the
 * content, e.g. on the timeline.
 *
 * @param index  zero based row index, or <code>null</code> below the rows
 * @param rowUid UID of the row's step, also when the point is on the background
 *               of the row. <code>null</code> below the rows.
 * @param uid    UID of the step or sub step at the point, or <code>null</code>
 *               on the background
 * @param date   date and time at the point in the Gantt's time zone, or
 *               <code>null</code> past the end of the timeline
 * @see Gantt#addContextMenu(com.vaadin.flow.function.SerializableBiConsumer)
 */
public record GanttTarget(Integer index, String rowUid, String uid, LocalDateTime date) implements Serializable {
}
