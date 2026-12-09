package org.vaadin.tltv.gantt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.vaadin.tltv.gantt.model.VisibleRange;

import com.vaadin.flow.internal.JacksonUtils;

import tools.jackson.databind.node.ObjectNode;

/**
 * Tests for converting the web component's <code>getVisibleRange()</code>
 * result into {@link VisibleRange}.
 */
class VisibleRangeTest {

    @Test
    void parsesStartAndEnd() {
        ObjectNode result = JacksonUtils.createObjectNode();
        result.put("start", "2026-12-09T13:00:00");
        result.put("end", "2027-01-20T08:30:00");

        assertEquals(new VisibleRange(LocalDateTime.of(2026, 12, 9, 13, 0), LocalDateTime.of(2027, 1, 20, 8, 30)),
                Gantt.toVisibleRange(result));
    }

    @Test
    void nullWhenTimelineIsNotRendered() {
        assertNull(Gantt.toVisibleRange(null));
        assertNull(Gantt.toVisibleRange(JacksonUtils.getMapper().nullNode()));
    }

    @Test
    void callbackIsRequired() {
        assertThrows(NullPointerException.class, () -> new Gantt().fetchVisibleRange(null));
    }
}
