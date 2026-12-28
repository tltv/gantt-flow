package org.vaadin.tltv.gantt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.local.ValueSignal;

class StepListSignalTest {

    private final StepListSignal<String> signal = new StepListSignal<>();

    @BeforeEach
    void addValues() {
        signal.insertAllLast(List.of("a", "b", "c", "d"));
    }

    @Test
    void reorderKeepsEntrySignals() {
        List<ValueSignal<String>> before = signal.peek();

        signal.reorder(List.of("c", "d", "b", "a"));

        assertEquals(List.of("c", "d", "b", "a"), signal.peekValues().toList());
        assertSame(before.get(0), signal.peek().get(3));
        assertSame(before.get(2), signal.peek().get(0));
    }

    @Test
    void reorderNotifiesOnceAndOnlyWhenChanged() {
        List<Integer> runs = new ArrayList<>();
        Signal.unboundEffect(() -> {
            runs.add(signal.get().size());
        });

        signal.reorder(List.of("d", "c", "b", "a"));
        assertEquals(2, runs.size());

        signal.reorder(List.of("d", "c", "b", "a"));
        assertEquals(2, runs.size());
    }

    @Test
    void reorderWithDifferentValuesFails() {
        assertThrows(IllegalArgumentException.class, () -> signal.reorder(List.of("a", "b", "c")));
        assertThrows(IllegalArgumentException.class, () -> signal.reorder(List.of("a", "b", "c", "x")));
        assertThrows(IllegalArgumentException.class, () -> signal.reorder(List.of("a", "b", "c", "c")));

        assertEquals(List.of("a", "b", "c", "d"), signal.peekValues().toList());
    }
}
