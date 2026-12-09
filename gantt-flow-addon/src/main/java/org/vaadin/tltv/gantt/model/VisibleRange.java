package org.vaadin.tltv.gantt.model;

import java.io.Serializable;
import java.time.LocalDateTime;

import org.vaadin.tltv.gantt.Gantt;

/**
 * Part of the timeline currently visible in the {@link Gantt} content.
 *
 * @param start date and time at the left edge of the visible area, in the
 *              Gantt's time zone
 * @param end   date and time at the right edge of the visible area, in the
 *              Gantt's time zone
 * @see Gantt#fetchVisibleRange(com.vaadin.flow.function.SerializableConsumer)
 */
public record VisibleRange(LocalDateTime start, LocalDateTime end) implements Serializable {
}
