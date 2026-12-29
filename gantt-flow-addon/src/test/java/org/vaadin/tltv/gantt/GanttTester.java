package org.vaadin.tltv.gantt;

import com.vaadin.browserless.ComponentTester;
import com.vaadin.browserless.Tests;
import com.vaadin.flow.internal.JacksonUtils;

import tools.jackson.databind.node.ObjectNode;

/**
 * Browserless tester for {@link Gantt}. Fires the DOM events that the
 * <code>gantt-element</code> web component sends after user interactions, with
 * the same event data keys as the client.
 */
@Tests(Gantt.class)
public class GanttTester extends ComponentTester<Gantt> {

    public GanttTester(Gantt component) {
        super(component);
    }

    /** Simulates the user dragging a step or sub step, possibly to another row. */
    public void moveStep(String uid, String newUid, String start, String end) {
        ensureComponentIsUsable();
        ObjectNode data = JacksonUtils.createObjectNode();
        data.put("event.detail.uid", uid);
        data.put("event.detail.newUid", newUid);
        data.put("event.detail.start", start);
        data.put("event.detail.end", end);
        fireDomEvent("ganttStepMove", data);
    }

    /**
     * Simulates the user dragging a step to another row with live row
     * reordering: the client decides the new parent (null for a root step).
     */
    public void moveStep(String uid, String newUid, String newParentUid, String start, String end) {
        ensureComponentIsUsable();
        ObjectNode data = JacksonUtils.createObjectNode();
        data.put("event.detail.uid", uid);
        data.put("event.detail.newUid", newUid);
        data.put("'newParentUid' in event.detail", true);
        data.put("event.detail.newParentUid", newParentUid);
        data.put("event.detail.start", start);
        data.put("event.detail.end", end);
        fireDomEvent("ganttStepMove", data);
    }

    /** Simulates the user resizing a step or sub step. */
    public void resizeStep(String uid, String start, String end) {
        ensureComponentIsUsable();
        ObjectNode data = JacksonUtils.createObjectNode();
        data.put("event.detail.uid", uid);
        data.put("event.detail.start", start);
        data.put("event.detail.end", end);
        fireDomEvent("ganttStepResize", data);
    }

    /** Simulates the user clicking a step or sub step. */
    public void clickStep(String uid, String date) {
        ensureComponentIsUsable();
        ObjectNode data = JacksonUtils.createObjectNode();
        data.put("event.detail.uid", uid);
        data.put("event.detail.date", date);
        fireDomEvent("ganttStepClick", data);
    }

    /** Simulates the user clicking the background of the given row. */
    public void clickBackground(Integer index, String rowUid, String date, int button) {
        ensureComponentIsUsable();
        ObjectNode data = JacksonUtils.createObjectNode();
        data.put("event.detail.index", index);
        data.put("event.detail.rowUid", rowUid);
        data.put("event.detail.date", date);
        data.put("event.detail.event.button", button);
        fireDomEvent("ganttBackgroundClick", data);
    }

    /** Simulates the user opening the context menu. Values are null like in the client. */
    public void openContextMenu(Integer index, String rowUid, String uid, String date) {
        ensureComponentIsUsable();
        ObjectNode data = JacksonUtils.createObjectNode();
        ObjectNode detail = data.putObject("event.detail");
        detail.put("index", index);
        detail.put("rowUid", rowUid);
        detail.put("uid", uid);
        detail.put("date", date);
        fireDomEvent("vaadin-context-menu-before-open", data);
    }
}
