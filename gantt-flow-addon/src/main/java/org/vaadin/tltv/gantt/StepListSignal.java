package org.vaadin.tltv.gantt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.vaadin.flow.signals.local.ListSignal;
import com.vaadin.flow.signals.local.ValueSignal;

/**
 * {@link ListSignal} that can move many entries with a single change
 * notification.
 */
class StepListSignal<T> extends ListSignal<T> {

	/**
	 * Reorders the entries. Entry signals are kept, so elements bound to them are
	 * moved and not recreated.
	 *
	 * @param order the same value instances as in this list, in the new order
	 * @throws IllegalArgumentException if the values are not the same as in this
	 *                                  list
	 */
	void reorder(List<T> order) {
		lock();
		try {
			checkPreconditions();
			List<ValueSignal<T>> entries = getSignalValue();
			Map<T, ValueSignal<T>> entriesByValue = new IdentityHashMap<>();
			entries.forEach(entry -> entriesByValue.put(entry.peek(), entry));
			List<ValueSignal<T>> reordered = new ArrayList<>(order.size());
			for (T value : order) {
				ValueSignal<T> entry = entriesByValue.remove(value);
				if (entry == null) {
					throw new IllegalArgumentException("Value is not in the list or is given twice: " + value);
				}
				reordered.add(entry);
			}
			if (reordered.size() != entries.size()) {
				throw new IllegalArgumentException("New order must have all the values of the list");
			}
			if (!reordered.equals(entries)) {
				setSignalValue(Collections.unmodifiableList(reordered));
			}
		} finally {
			unlock();
		}
	}
}
