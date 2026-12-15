package org.vaadin.tltv.gantt.element;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.vaadin.tltv.gantt.TestSteps.step;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.vaadin.tltv.gantt.model.Step;

import com.vaadin.browserless.BrowserlessUIContext;
import com.vaadin.browserless.ComponentTester;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.internal.JacksonUtils;

class StepElementTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 8, 30);
    private static final LocalDateTime END = LocalDateTime.of(2026, 1, 2, 16, 45);

    private Div container;
    private BrowserlessUIContext window;
    private Step model;
    private StepElement stepElement;

    @BeforeEach
    void setUp() {
        container = new Div();
        window = BrowserlessUIContext.forComponent(container);
        model = step("uid", START, END);
        model.setCaption("Caption");
        model.setBackgroundColor("red");
        stepElement = new StepElement(model);
        container.add(stepElement);
    }

    @AfterEach
    void tearDown() {
        window.close();
    }

    // model

    @Test
    void constructorCopiesModel() {
        assertSame(model, stepElement.getModel());
        assertEquals("uid", stepElement.getUid());
        assertEquals("uid", stepElement.getElement().getProperty("uid"));
        assertEquals("Caption", stepElement.getCaption());
        assertEquals("red", stepElement.getBackgroundColor());
        assertEquals(LocalDateTime.of(2026, 1, 1, 8, 30), stepElement.getStartDateTime());
        assertEquals(LocalDateTime.of(2026, 1, 2, 16, 45), stepElement.getEndDateTime());
    }

    @Test
    void uidIsFixedAtConstruction() {
        model.setUid("changed");
        stepElement.refresh();

        assertEquals("uid", stepElement.getUid());
    }

    @Test
    void refreshCopiesModelChanges() {
        model.setCaption("New");
        model.setBackgroundColor("blue");
        model.setStartDate(START.plusDays(1));
        model.setEndDate(END.plusDays(1));

        stepElement.refresh();

        assertEquals("New", stepElement.getCaption());
        assertEquals("blue", stepElement.getBackgroundColor());
        assertEquals(LocalDateTime.of(2026, 1, 2, 8, 30), stepElement.getStartDateTime());
        assertEquals(LocalDateTime.of(2026, 1, 3, 16, 45), stepElement.getEndDateTime());
    }

    @Test
    void settersDoNotChangeModel() {
        stepElement.setCaption("Element caption");
        stepElement.setBackgroundColor("green");
        stepElement.setStartDateTime(START.plusDays(5));
        stepElement.setEndDateTime(END.plusDays(5));

        assertEquals("Element caption", stepElement.getCaption());
        assertEquals("green", stepElement.getBackgroundColor());
        assertEquals(LocalDateTime.of(2026, 1, 6, 8, 30), stepElement.getStartDateTime());
        assertEquals(LocalDateTime.of(2026, 1, 7, 16, 45), stepElement.getEndDateTime());
        assertEquals("Caption", model.getCaption());
        assertEquals(START, model.getStartDate());
    }

    @Test
    void nullBackgroundColorClearsAttribute() {
        model.setBackgroundColor(null);
        stepElement.refresh();

        assertNull(stepElement.getBackgroundColor());
        assertFalse(stepElement.getElement().hasAttribute("backgroundColor"));
    }

    @Test
    void nullCaptionClearsAttribute() {
        model.setCaption(null);
        stepElement.refresh();

        assertNull(stepElement.getCaption());
        assertFalse(stepElement.getElement().hasAttribute("caption"));
    }

    @Test
    void stepIsMovableAndResizableByDefault() {
        assertTrue(stepElement.isMovable());
        assertTrue(stepElement.isResizable());
        assertEquals("true", stepElement.getElement().getAttribute("movable"));
        assertEquals("true", stepElement.getElement().getAttribute("resizable"));
    }

    @Test
    void constructorCopiesMovableAndResizable() {
        Step step = step("locked");
        step.setMovable(false);
        step.setResizable(false);

        StepElement element = new StepElement(step);

        assertFalse(element.isMovable());
        assertFalse(element.isResizable());
        assertEquals("false", element.getElement().getAttribute("movable"));
        assertEquals("false", element.getElement().getAttribute("resizable"));
    }

    @Test
    void refreshCopiesMovableAndResizable() {
        model.setMovable(false);
        model.setResizable(false);
        stepElement.refresh();

        assertFalse(stepElement.isMovable());
        assertFalse(stepElement.isResizable());

        model.setMovable(true);
        model.setResizable(true);
        stepElement.refresh();

        assertTrue(stepElement.isMovable());
        assertTrue(stepElement.isResizable());
    }

    @Test
    void stepWithNullBackgroundColorCanBeCreated() {
        Step step = step("no-color");
        step.setBackgroundColor(null);

        StepElement element = new StepElement(step);

        assertNull(element.getBackgroundColor());
    }

    // child components

    @Test
    void addedComponentGetsStepContentSlot() {
        Span content = new Span("content");

        stepElement.add(content);

        assertEquals("step-content", content.getElement().getAttribute("slot"));
        assertSame(stepElement, content.getParent().orElseThrow());
    }

    @Test
    void addedComponentKeepsExistingSlot() {
        Span content = new Span("content");
        content.getElement().setAttribute("slot", "custom");

        stepElement.add(content);

        assertEquals("custom", content.getElement().getAttribute("slot"));
    }

    @Test
    void addedStepElementGetsNoSlot() {
        StepElement child = new StepElement(step("child"));

        stepElement.add(child);

        assertNull(child.getElement().getAttribute("slot"));
        assertSame(stepElement, child.getParent().orElseThrow());
    }

    @Test
    void addNullComponentThrows() {
        assertThrows(NullPointerException.class, () -> stepElement.add((Component) null));
    }

    // tooltips

    @Test
    void addTooltipWithoutText() {
        Tooltip tooltip = stepElement.addTooltip();

        assertNull(tooltip.getText());
        assertEquals(Tooltip.TooltipPosition.TOP_START, tooltip.getPosition());
        assertEquals(List.of(tooltip), stepElement.getTooltips());
    }

    @Test
    void addTooltipWithText() {
        Tooltip tooltip = stepElement.addTooltip("Tooltip text");

        assertEquals("Tooltip text", tooltip.getText());
        assertEquals(Tooltip.TooltipPosition.TOP_START, tooltip.getPosition());
    }

    @Test
    void addTooltipCopiesTooltipSettings() {
        Tooltip template = Tooltip.forComponent(new Span()).withText("Template");
        template.setPosition(Tooltip.TooltipPosition.BOTTOM);
        template.setFocusDelay(100);
        template.setHideDelay(200);
        template.setHoverDelay(300);
        template.setManual(true);

        Tooltip tooltip = stepElement.addTooltip(template);

        assertEquals("Template", tooltip.getText());
        assertEquals(Tooltip.TooltipPosition.BOTTOM, tooltip.getPosition());
        assertEquals(100, tooltip.getFocusDelay());
        assertEquals(200, tooltip.getHideDelay());
        assertEquals(300, tooltip.getHoverDelay());
        assertTrue(tooltip.isManual());
        assertEquals(List.of(tooltip), stepElement.getTooltips());
    }

    @Test
    void getTooltipsIsUnmodifiable() {
        stepElement.addTooltip("a");
        stepElement.addTooltip("b");

        assertEquals(2, stepElement.getTooltips().size());
        assertThrows(UnsupportedOperationException.class, () -> stepElement.getTooltips().clear());
    }

    // context menus

    @Test
    void addContextMenuRegistersBuilder() {
        BiConsumer<ContextMenu, String> builder = (menu, uid) -> {
        };

        stepElement.addContextMenu(builder);

        assertEquals(List.of(builder), stepElement.getContextMenuBuilders());
    }

    @Test
    void getContextMenuBuildersReturnsCopy() {
        stepElement.addContextMenu((menu, uid) -> {
        });

        stepElement.getContextMenuBuilders().clear();

        assertEquals(1, stepElement.getContextMenuBuilders().size());
    }

    @Test
    void contextMenuBuilderIsCalledBeforeOpen() {
        List<String> builtFor = new ArrayList<>();
        List<ContextMenu> menus = new ArrayList<>();
        stepElement.addContextMenu((menu, uid) -> {
            builtFor.add(uid);
            menus.add(menu);
            menu.removeAll();
            menu.addItem("Item for " + uid);
        });

        new StepElementUser(stepElement).openContextMenu();

        assertEquals(List.of("uid"), builtFor);
        assertSame(stepElement, menus.get(0).getTarget());
        assertEquals(1, menus.get(0).getItems().size());
    }

    @Test
    void removeFromParentRemovesElementAndContextMenuBuilders() {
        List<String> builtFor = new ArrayList<>();
        stepElement.addContextMenu((menu, uid) -> builtFor.add(uid));
        stepElement.addContextMenu((menu, uid) -> builtFor.add(uid));

        stepElement.removeFromParent();

        assertTrue(stepElement.getParent().isEmpty());
        assertEquals(List.of(), stepElement.getContextMenuBuilders());

        container.add(stepElement);
        new StepElementUser(stepElement).openContextMenu();
        assertEquals(List.of(), builtFor);
    }

    /** Fires the DOM event that the context menu sends before it opens. */
    private static class StepElementUser extends ComponentTester<StepElement> {

        StepElementUser(StepElement component) {
            super(component);
        }

        void openContextMenu() {
            ensureComponentIsUsable();
            var data = JacksonUtils.createObjectNode();
            data.put("element.uid", getComponent().getUid());
            fireDomEvent("vaadin-context-menu-before-open", data);
        }
    }
}
