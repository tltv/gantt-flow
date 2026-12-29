package org.vaadin.tltv.gantt.element;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

import org.vaadin.tltv.gantt.model.GanttStep;
import org.vaadin.tltv.gantt.util.GanttUtil;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.shared.Registration;

/**
 * {@link StepElement} represents <code>gantt-step-element</code> element in the DOM.
 */
@Tag("gantt-step-element")
public class StepElement extends Component implements HasComponents {

	private final String uid;
	
	private GanttStep model;
	
	private final List<BiConsumer<ContextMenu, String>> contextMenuBuilders = new ArrayList<>();
	private final List<Registration> contextMenuDomListenerRegistrations = new ArrayList<>();
	private final List<Tooltip> tooltips = new ArrayList<>();
	
	public StepElement(GanttStep model) {
		this.model = model;
		this.uid = model.getUid();
		
		getElement().setProperty("uid", this.uid);
		refresh();
	}
	
	public void refresh() {
		setCaption(model.getCaption());
		setBackgroundColor(model.getBackgroundColor());
		setStartDateTime(model.getStartDate());
		setEndDateTime(model.getEndDate());
		setMovable(model.isMovable());
		setResizable(model.isResizable());
	}
	
	public String getUid() {
		return uid;
	}
	
	public GanttStep getModel() {
		return model;
	}

	/**
	 * Sets the uid of the parent step in a tree of steps. A step dragged to
	 * another row takes its descendant rows along. <code>null</code> clears it.
	 */
	public void setParentUid(String parentUid) {
		setOrRemoveAttribute("parentuid", parentUid);
	}

	public String getParentUid() {
		return getElement().getAttribute("parentuid");
	}

	/** Sets caption text. <code>null</code> clears it. */
	public void setCaption(String caption) {
		setOrRemoveAttribute("caption", caption);
	}
	
	public String getCaption() {
		return getElement().getAttribute("caption");
	}
	
	/** Sets background color like '#000000' or 'red'. <code>null</code> clears it. */
	public void setBackgroundColor(String backgroundColor) {
		setOrRemoveAttribute("backgroundColor", backgroundColor);
	}
	
	public String getBackgroundColor() {
		return getElement().getAttribute("backgroundColor");
	}
	
	/**
	 * Sets whether users can move this step. Has effect only when the Gantt allows
	 * moving steps.
	 */
	public void setMovable(boolean movable) {
		getElement().setAttribute("movable", Boolean.toString(movable));
	}

	public boolean isMovable() {
		return !"false".equals(getElement().getAttribute("movable"));
	}

	/**
	 * Sets whether users can resize this step. Has effect only when the Gantt
	 * allows resizing steps.
	 */
	public void setResizable(boolean resizable) {
		getElement().setAttribute("resizable", Boolean.toString(resizable));
	}

	public boolean isResizable() {
		return !"false".equals(getElement().getAttribute("resizable"));
	}

	private void setOrRemoveAttribute(String attribute, String value) {
		if (value == null) {
			getElement().removeAttribute(attribute);
		} else {
			getElement().setAttribute(attribute, value);
		}
	}

	public void setStartDateTime(LocalDateTime startDateTime) {
		getElement().setAttribute("start", GanttUtil.formatDateTime(startDateTime));
	}

	public LocalDateTime getStartDateTime() {
		return GanttUtil.parseLocalDateTime(getElement().getAttribute("start"));
	}

	public void setEndDateTime(LocalDateTime endDateTime) {
		getElement().setAttribute("end", GanttUtil.formatDateTime(endDateTime));
	}

	public LocalDateTime getEndDateTime() {
		return GanttUtil.parseLocalDateTime(getElement().getAttribute("end"));
	}

	/**
	 * Remove element from the parent and clear all context menu listeners ({@link #getContextMenuBuilders()}).
	 */
	public void removeFromParent() {
		contextMenuDomListenerRegistrations.forEach(Registration::remove);
		getElement().removeFromParent();
	}
	
	/**
	 * Adds dynamic context menu. Builder is responsible rebuilding the context menu
	 * items for the given UID.
	 * 
	 * @param builder Context menu builder with {@link ContextMenu} instance to
	 *                build and target step's UID.
	 */
	public void addContextMenu(BiConsumer<ContextMenu, String> builder) {
		this.contextMenuBuilders.add(builder);
		ContextMenu contextMenu = new ContextMenu();
		contextMenu.setTarget(this);
		var reg = getElement().addEventListener("vaadin-context-menu-before-open", event -> {
			builder.accept(contextMenu, event.getEventData().get("element.uid").asString());
			GanttUtil.renderContextMenuItems(contextMenu);
		}).addEventData("element.uid");
		contextMenuDomListenerRegistrations.add(new Registration() {
			private static final long serialVersionUID = 7711223599693115951L;
			@Override
			public void remove() {
				reg.remove();
				contextMenuBuilders.remove(builder);
			}
		});
	}
	
	public List<BiConsumer<ContextMenu, String>> getContextMenuBuilders() {
		return contextMenuBuilders.stream().collect(Collectors.toList());
	}

	/** Create and return new Tooltip instance attached to this step. */
	public Tooltip addTooltip() {
		return addTooltip((String) null);
	}

	/** Create and return new Tooltip instance attached to this step with the given text. */
	public Tooltip addTooltip(String text) {
		var tooltip = Tooltip.forComponent(this).withText(text);
		tooltip.setPosition(Tooltip.TooltipPosition.TOP_START);
		tooltips.add(tooltip);
        return tooltip;	
	}

	/** Create and return new Tooltip instance attached to this step based on the given Tooltip data. */
	public Tooltip addTooltip(Tooltip tooltip) {
		var newTooltip = addTooltip(tooltip.getText());
		newTooltip.setPosition(tooltip.getPosition());
		newTooltip.setFocusDelay(tooltip.getFocusDelay());
		newTooltip.setHideDelay(tooltip.getHideDelay());
		newTooltip.setHoverDelay(tooltip.getHoverDelay());
		newTooltip.setManual(tooltip.isManual());
		return newTooltip;
	}

	/** Return all tooltips added to this step with addTooltip methods. */
	public List<Tooltip> getTooltips() {
		return Collections.unmodifiableList(this.tooltips);
	}

	@Override
	public void add(Collection<Component> components) {
		for (Component component : components) {
			Objects.requireNonNull(component,
					"Component to add cannot be null");
			if (!(component instanceof StepElement) && component.getElement().getAttribute("slot") == null) {
				component.getElement().setAttribute("slot", "step-content");
			}
		}
		HasComponents.super.add(components);
	}
}
