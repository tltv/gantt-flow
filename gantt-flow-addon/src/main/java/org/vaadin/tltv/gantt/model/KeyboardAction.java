package org.vaadin.tltv.gantt.model;

import java.util.List;

import org.vaadin.tltv.gantt.Gantt;
import org.vaadin.tltv.gantt.event.GanttClickEvent;
import org.vaadin.tltv.gantt.event.StepClickEvent;
import org.vaadin.tltv.gantt.event.StepMoveEvent;
import org.vaadin.tltv.gantt.event.StepResizeEvent;

/**
 * Action of the keyboard navigation, see
 * {@link Gantt#setKeyboardNavigation(boolean)}. The first part of the name
 * tells what is focused: the content, a row, a step, or a step in move mode.
 * Keys are changed with {@link Gantt#setKeys(KeyboardAction, String...)}.
 */
public enum KeyboardAction {

	// When the content is focused
	/** Focus the first visible row. Default: <code>Enter</code>. */
	CONTENT_ENTER("content", "enter", "Enter"),
	/** Fire a {@link GanttClickEvent} without a row. Default: <code>Space</code>. */
	CONTENT_CLICK("content", "click", "Space"),
	/** Leave the Gantt. Default: <code>Escape</code>. */
	CONTENT_LEAVE("content", "leave", "Escape"),
	// When a row is focused
	/** Focus the previous row. Default: <code>ArrowUp</code>. */
	ROW_UP("row", "up", "ArrowUp"),
	/** Focus the next row. Default: <code>ArrowDown</code>. */
	ROW_DOWN("row", "down", "ArrowDown"),
	/** Scroll left. Default: <code>ArrowLeft</code>. */
	ROW_LEFT("row", "left", "ArrowLeft"),
	/** Scroll right. Default: <code>ArrowRight</code>. */
	ROW_RIGHT("row", "right", "ArrowRight"),
	/** Focus the row's step. Default: <code>Enter</code>. */
	ROW_ENTER("row", "enter", "Enter"),
	/** Fire a {@link GanttClickEvent} for the row. Default: <code>Space</code>. */
	ROW_CLICK("row", "click", "Space"),
	/** Focus the content. Default: <code>Backspace</code>, <code>Escape</code>. */
	ROW_BACK("row", "back", "Backspace", "Escape"),
	// When a step is focused
	/** Focus the step of the previous row. Default: <code>ArrowUp</code>. */
	STEP_UP("step", "up", "ArrowUp"),
	/** Focus the step of the next row. Default: <code>ArrowDown</code>. */
	STEP_DOWN("step", "down", "ArrowDown"),
	/** Focus the previous step or sub-step in the row. Default: <code>ArrowLeft</code>. */
	STEP_LEFT("step", "left", "ArrowLeft"),
	/** Focus the next step or sub-step in the row. Default: <code>ArrowRight</code>. */
	STEP_RIGHT("step", "right", "ArrowRight"),
	/** Start move mode, if the step can be moved or resized. Default: <code>Enter</code>. */
	STEP_ENTER("step", "enter", "Enter"),
	/** Fire a {@link StepClickEvent}. Default: <code>Space</code>. */
	STEP_CLICK("step", "click", "Space"),
	/** Focus the row. Default: <code>Backspace</code>. */
	STEP_BACK("step", "back", "Backspace"),
	/** Focus the content. Default: <code>Escape</code>. */
	STEP_LEAVE("step", "leave", "Escape"),
	// When a step is in move mode
	/** Move to the previous row. Default: <code>ArrowUp</code>. */
	MOVE_UP("move", "up", "ArrowUp"),
	/** Move to the next row. Default: <code>ArrowDown</code>. */
	MOVE_DOWN("move", "down", "ArrowDown"),
	/** Move earlier. Default: <code>ArrowLeft</code>. */
	MOVE_LEFT("move", "left", "ArrowLeft"),
	/** Move later. Default: <code>ArrowRight</code>. */
	MOVE_RIGHT("move", "right", "ArrowRight"),
	/** Move the start earlier. Default: <code>Shift+ArrowLeft</code>. */
	MOVE_START_LEFT("move", "startLeft", "Shift+ArrowLeft"),
	/** Move the start later. Default: <code>Shift+ArrowRight</code>. */
	MOVE_START_RIGHT("move", "startRight", "Shift+ArrowRight"),
	/** Move the end earlier. Default: <code>Ctrl+ArrowLeft</code>, <code>Meta+ArrowLeft</code>. */
	MOVE_END_LEFT("move", "endLeft", "Ctrl+ArrowLeft", "Meta+ArrowLeft"),
	/** Move the end later. Default: <code>Ctrl+ArrowRight</code>, <code>Meta+ArrowRight</code>. */
	MOVE_END_RIGHT("move", "endRight", "Ctrl+ArrowRight", "Meta+ArrowRight"),
	/** Accept the new position. Fires a {@link StepMoveEvent}, a {@link StepResizeEvent} or both. Default: <code>Enter</code>. */
	MOVE_ACCEPT("move", "accept", "Enter"),
	/** Cancel the move. Default: <code>Escape</code>. */
	MOVE_CANCEL("move", "cancel", "Escape");

	private final String level;
	private final String action;
	private final List<String> defaultKeys;

	KeyboardAction(String level, String action, String... defaultKeys) {
		this.level = level;
		this.action = action;
		this.defaultKeys = List.of(defaultKeys);
	}

	/** Returns the focus level in the web component's key bindings, e.g. <code>step</code>. */
	public String getLevel() {
		return level;
	}

	/** Returns the action's name in the web component's key bindings, e.g. <code>enter</code>. */
	public String getAction() {
		return action;
	}

	/** Returns the keys used when no others are set. */
	public List<String> getDefaultKeys() {
		return defaultKeys;
	}
}
