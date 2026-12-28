package org.vaadin.tltv.gantt.model;

import org.vaadin.tltv.gantt.Gantt;

import com.vaadin.flow.component.treegrid.TreeGrid;

/**
 * A step inside {@link Gantt} component.
 */
public class Step extends GanttStep {

    private Step predecessor;
    private Step parent;

    /**
     * Gets the predecessor step. See {@link #setPredecessor(Step)}.
     *
     * @return predecessor step or <code>null</code>
     */
    public Step getPredecessor() {
        return predecessor;
    }

    /**
     * Sets the predecessor step. It marks a connection from the predecessor to
     * this step, like this step depending on the predecessor. It's not the same
     * as the parent step, see {@link #setParent(Step)}. The connection is not
     * drawn currently.
     *
     * @param predecessor predecessor step or <code>null</code>
     */
    public void setPredecessor(Step predecessor) {
        this.predecessor = predecessor;
    }

    /**
     * Gets the parent step in a tree of steps, or <code>null</code> for a root
     * step. With a caption {@link TreeGrid} in the {@link Gantt}, the Gantt keeps
     * this in sync with the tree grid's data.
     *
     * @return parent step or <code>null</code>
     */
    public Step getParent() {
        return parent;
    }

    /**
     * Sets the parent step in a tree of steps. <code>null</code> makes this a
     * root step. A step dragged to another row takes its descendant rows along.
     * Call {@link Gantt#refresh(String)} for a step already in the Gantt to show
     * the change.
     * <p>
     * With a caption {@link TreeGrid} in the {@link Gantt}, the tree grid's data
     * decides the parents, and the Gantt overwrites this with the parent in the
     * tree data. Change the hierarchy in the tree grid's data instead.
     *
     * @param parent parent step or <code>null</code>
     * @throws IllegalArgumentException if the parent is this step or one of its
     *                                  descendants
     */
    public void setParent(Step parent) {
        for (Step ancestor = parent; ancestor != null; ancestor = ancestor.getParent()) {
            if (ancestor.equals(this)) {
                throw new IllegalArgumentException("Step can't be its own ancestor");
            }
        }
        this.parent = parent;
    }
}
