package org.vaadin.tltv.gantt.event;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks an event constructor that Flow ignores for DOM events because its
 * parameters have no <code>@EventData</code>. Don't annotate them: Flow fails
 * with more than one constructor annotated with <code>@EventData</code>.
 */
@Target(ElementType.CONSTRUCTOR)
@Retention(RetentionPolicy.SOURCE)
@interface NotForDomEvents {
}
