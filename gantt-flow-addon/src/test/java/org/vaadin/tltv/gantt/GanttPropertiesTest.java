package org.vaadin.tltv.gantt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.vaadin.tltv.gantt.model.KeyboardAction;
import org.vaadin.tltv.gantt.model.Resolution;

import com.vaadin.flow.dom.JsFunction;

/**
 * Tests for {@link Gantt} properties that are stored in the element and work
 * without attaching the component.
 */
class GanttPropertiesTest {

    private final Gantt gantt = new Gantt();

    @Test
    void defaults() {
        assertEquals(Resolution.Day, gantt.getResolution());
        assertEquals(TimeZone.getTimeZone("Europe/London"), gantt.getTimeZone());
        assertEquals(LocalDate.now(), gantt.getStartDate());
        assertEquals(LocalDate.now().plusMonths(1), gantt.getEndDate());
        assertEquals(Locale.forLanguageTag(Locale.getDefault().toLanguageTag()), gantt.getLocale());
        assertFalse(gantt.isTwelveHourClock());
        assertTrue(gantt.isYearRowVisible());
        assertTrue(gantt.isMonthRowVisible());
        assertFalse(gantt.isCurrentTimeVisible());
        assertFalse(gantt.isHierarchyLinesVisible());
        assertTrue(gantt.isMovableSteps());
        assertTrue(gantt.isResizableSteps());
        assertTrue(gantt.isMovableStepsBetweenRows());
        assertFalse(gantt.isSnapToResolution());
        assertFalse(gantt.isLiveRowReordering());
        assertEquals(Duration.ZERO, gantt.getSnapOffset());
        assertNull(gantt.getSnapFunction());
        assertTrue(gantt.isStepCaptionOverflow());
        assertFalse(gantt.isKeyboardNavigation());
        assertEquals(List.of("Backspace", "Escape"), gantt.getKeys(KeyboardAction.ROW_BACK));
    }

    @Test
    void keys() {
        gantt.setKeys(KeyboardAction.STEP_ENTER, "Ctrl+Shift+Enter");
        gantt.setKeys(KeyboardAction.STEP_CLICK, "Space", "F2");
        gantt.setKeys(KeyboardAction.MOVE_START_LEFT);
        assertEquals(List.of("Ctrl+Shift+Enter"), gantt.getKeys(KeyboardAction.STEP_ENTER));
        assertEquals(List.of(), gantt.getKeys(KeyboardAction.MOVE_START_LEFT));
        assertEquals("{\"step\":{\"enter\":[\"Ctrl+Shift+Enter\"],\"click\":[\"Space\",\"F2\"]},\"move\":{\"startLeft\":[]}}",
                keyBindings());

        gantt.resetKeys(KeyboardAction.STEP_ENTER);
        assertEquals(List.of("Enter"), gantt.getKeys(KeyboardAction.STEP_ENTER));
        assertEquals("{\"step\":{\"click\":[\"Space\",\"F2\"]},\"move\":{\"startLeft\":[]}}", keyBindings());

        gantt.resetKeys();
        assertEquals("{}", keyBindings());
    }

    @Test
    void invalidKeysAreRejected() {
        assertThrows(NullPointerException.class, () -> gantt.setKeys(null, "Enter"));
        assertThrows(NullPointerException.class, () -> gantt.setKeys(KeyboardAction.STEP_ENTER, (String) null));
        assertThrows(IllegalArgumentException.class, () -> gantt.setKeys(KeyboardAction.STEP_ENTER, " "));
        assertEquals(List.of("Enter"), gantt.getKeys(KeyboardAction.STEP_ENTER));
    }

    private String keyBindings() {
        return gantt.getElement().getPropertyRaw("keyBindings").toString();
    }

    @Test
    void snapOffset() {
        gantt.setSnapOffset(Duration.ofHours(8));
        assertEquals("PT8H", gantt.getElement().getProperty("snapOffset"));
        assertEquals(Duration.ofHours(8), gantt.getSnapOffset());

        // sign before "P", as the web component expects
        gantt.setSnapOffset(Duration.ofDays(-1).plusMinutes(-30));
        assertEquals("-PT24H30M", gantt.getElement().getProperty("snapOffset"));
        assertEquals(Duration.ofDays(-1).plusMinutes(-30), gantt.getSnapOffset());

        gantt.setSnapOffset(null);
        assertFalse(gantt.getElement().hasProperty("snapOffset"));
        assertEquals(Duration.ZERO, gantt.getSnapOffset());
    }

    @Test
    void snapFunction() {
        gantt.setSnapFunction("return context.snap(date);");
        assertEquals("return context.snap(date);", gantt.getSnapFunction());

        gantt.setSnapFunction(" ");
        assertNull(gantt.getSnapFunction());
    }

    @Test
    void snapJsFunction() {
        gantt.setSnapFunction("return date;");
        gantt.setSnapJsFunction(JsFunction.of("return new Date($0);", 1));
        assertEquals("return new Date($0);", gantt.getSnapFunction());

        // the last one set is used
        gantt.setSnapFunction("return date;");
        assertEquals("return date;", gantt.getSnapFunction());

        gantt.setSnapJsFunction(JsFunction.of("return d;").withArguments("d"));
        assertEquals("return d;", gantt.getSnapFunction());

        gantt.setSnapJsFunction(null);
        assertNull(gantt.getSnapFunction());
    }

    @Test
    void stepCaptionOverflow() {
        gantt.setStepCaptionOverflow(false);
        assertFalse(gantt.isStepCaptionOverflow());
        assertEquals("false", gantt.getElement().getAttribute("step-caption-overflow"));

        gantt.setStepCaptionOverflow(true);
        assertTrue(gantt.isStepCaptionOverflow());
        assertFalse(gantt.getElement().hasAttribute("step-caption-overflow"));
    }

    @ParameterizedTest
    @EnumSource(Resolution.class)
    void resolution(Resolution resolution) {
        gantt.setResolution(resolution);
        assertEquals(resolution, gantt.getResolution());
        assertEquals(resolution.name(), gantt.getElement().getAttribute("resolution"));
    }

    @Test
    void locale() {
        gantt.setLocale(Locale.of("fi", "FI"));

        assertEquals(Locale.of("fi", "FI"), gantt.getLocale());
        assertEquals("fi-FI", gantt.getElement().getAttribute("locale"));
        assertEquals(2, gantt.getElement().getProperty("firstDayOfWeek", -1));
    }

    @Test
    void localeUpdatesFirstDayOfWeek() {
        gantt.setLocale(Locale.US);
        assertEquals(1, gantt.getElement().getProperty("firstDayOfWeek", -1));

        gantt.setLocale(Locale.GERMANY);
        assertEquals(2, gantt.getElement().getProperty("firstDayOfWeek", -1));
    }

    @Test
    void timeZone() {
        gantt.setTimeZone(TimeZone.getTimeZone("Europe/Helsinki"));

        assertEquals(TimeZone.getTimeZone("Europe/Helsinki"), gantt.getTimeZone());
        assertEquals("Europe/Helsinki", gantt.getElement().getAttribute("zone"));
    }

    @Test
    void startAndEndDate() {
        gantt.setStartDate(LocalDate.of(2026, 2, 1));
        gantt.setEndDate(LocalDate.of(2026, 3, 31));

        assertEquals(LocalDate.of(2026, 2, 1), gantt.getStartDate());
        assertEquals(LocalDate.of(2026, 3, 31), gantt.getEndDate());
        assertEquals("2026-02-01", gantt.getElement().getAttribute("start"));
        assertEquals("2026-03-31", gantt.getElement().getAttribute("end"));
    }

    @ParameterizedTest
    @EnumSource(value = Resolution.class, names = { "Day", "Week", "Month", "Year" })
    void startAndEndDateTimeAreStartOfDayForDateResolutions(Resolution resolution) {
        gantt.setResolution(resolution);
        gantt.setStartDate(LocalDate.of(2026, 2, 1));
        gantt.setEndDate(LocalDate.of(2026, 3, 31));

        assertEquals(LocalDateTime.of(2026, 2, 1, 0, 0), gantt.getStartDateTime());
        assertEquals(LocalDateTime.of(2026, 3, 31, 0, 0), gantt.getEndDateTime());
    }

    @Test
    void startAndEndDateTimeAreTruncatedToHourForHourResolution() {
        gantt.setResolution(Resolution.Hour);
        gantt.setStartDateTime(LocalDateTime.of(2026, 2, 1, 8, 45, 10));
        gantt.setEndDateTime(LocalDateTime.of(2026, 2, 2, 16, 30));

        assertEquals(LocalDateTime.of(2026, 2, 1, 8, 0), gantt.getStartDateTime());
        assertEquals(LocalDateTime.of(2026, 2, 2, 16, 0), gantt.getEndDateTime());
        assertEquals("2026-02-01T08", gantt.getElement().getAttribute("start"));
        assertEquals("2026-02-02T16", gantt.getElement().getAttribute("end"));
    }

    @Test
    void endDateWithHourResolution() {
        gantt.setResolution(Resolution.Hour);
        gantt.setEndDateTime(LocalDateTime.of(2026, 2, 2, 16, 30));

        assertEquals(LocalDate.of(2026, 2, 2), gantt.getEndDate());
    }

    @Test
    void startDateWithHourResolution() {
        gantt.setResolution(Resolution.Hour);
        gantt.setStartDateTime(LocalDateTime.of(2026, 2, 1, 8, 45));

        assertEquals(LocalDate.of(2026, 2, 1), gantt.getStartDate());
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class, () -> gantt.setResolution(null));
        assertThrows(NullPointerException.class, () -> gantt.setLocale(null));
        assertThrows(NullPointerException.class, () -> gantt.setTimeZone(null));
        assertThrows(NullPointerException.class, () -> gantt.setStartDate(null));
        assertThrows(NullPointerException.class, () -> gantt.setEndDate(null));
        assertThrows(NullPointerException.class, () -> gantt.setStartDateTime(null));
        assertThrows(NullPointerException.class, () -> gantt.setEndDateTime(null));
    }

    static Stream<Arguments> booleanProperties() {
        return Stream.of(
                Arguments.of("twelveHourClock", (BooleanSetter) Gantt::setTwelveHourClock,
                        (Predicate<Gantt>) Gantt::isTwelveHourClock),
                Arguments.of("yearRowVisible", (BooleanSetter) Gantt::setYearRowVisible,
                        (Predicate<Gantt>) Gantt::isYearRowVisible),
                Arguments.of("monthRowVisible", (BooleanSetter) Gantt::setMonthRowVisible,
                        (Predicate<Gantt>) Gantt::isMonthRowVisible),
                Arguments.of("currentTimeVisible", (BooleanSetter) Gantt::setCurrentTimeVisible,
                        (Predicate<Gantt>) Gantt::isCurrentTimeVisible),
                Arguments.of("hierarchyLinesVisible", (BooleanSetter) Gantt::setHierarchyLinesVisible,
                        (Predicate<Gantt>) Gantt::isHierarchyLinesVisible),
                Arguments.of("movableSteps", (BooleanSetter) Gantt::setMovableSteps,
                        (Predicate<Gantt>) Gantt::isMovableSteps),
                Arguments.of("resizableSteps", (BooleanSetter) Gantt::setResizableSteps,
                        (Predicate<Gantt>) Gantt::isResizableSteps),
                Arguments.of("movableStepsBetweenRows", (BooleanSetter) Gantt::setMovableStepsBetweenRows,
                        (Predicate<Gantt>) Gantt::isMovableStepsBetweenRows),
                Arguments.of("snapToResolution", (BooleanSetter) Gantt::setSnapToResolution,
                        (Predicate<Gantt>) Gantt::isSnapToResolution),
                Arguments.of("liveRowReordering", (BooleanSetter) Gantt::setLiveRowReordering,
                        (Predicate<Gantt>) Gantt::isLiveRowReordering),
                Arguments.of("keyboardNavigation", (BooleanSetter) Gantt::setKeyboardNavigation,
                        (Predicate<Gantt>) Gantt::isKeyboardNavigation));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("booleanProperties")
    void booleanProperty(String property, BooleanSetter setter, Predicate<Gantt> getter) {
        setter.set(gantt, true);
        assertTrue(getter.test(gantt));
        assertTrue(gantt.getElement().getProperty(property, false));

        setter.set(gantt, false);
        assertFalse(getter.test(gantt));
        assertFalse(gantt.getElement().getProperty(property, true));
    }

    @Test
    void width() {
        assertSizeProperty(gantt::setWidth, "--gantt-element-width");
    }

    @Test
    void height() {
        assertSizeProperty(gantt::setHeight, "--gantt-element-height");
    }

    private void assertSizeProperty(Consumer<String> setter, String cssProperty) {
        setter.accept("500px");
        assertEquals("500px", gantt.getElement().getStyle().get(cssProperty));

        setter.accept(null);
        assertEquals("auto", gantt.getElement().getStyle().get(cssProperty));
    }

    @FunctionalInterface
    interface BooleanSetter {
        void set(Gantt gantt, boolean value);
    }
}
