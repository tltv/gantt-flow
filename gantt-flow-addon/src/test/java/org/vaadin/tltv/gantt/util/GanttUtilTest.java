package org.vaadin.tltv.gantt.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.vaadin.tltv.gantt.model.Resolution;

class GanttUtilTest {

    private static final LocalDateTime DATE_TIME = LocalDateTime.of(2026, 3, 5, 14, 7, 9);

    @Test
    void formatDateTime() {
        assertEquals("2026-03-05T14:07:09", GanttUtil.formatDateTime(DATE_TIME));
    }

    @Test
    void formatDate() {
        assertEquals("2026-03-05", GanttUtil.formatDate(DATE_TIME));
        assertEquals("2026-03-05", GanttUtil.formatDate(LocalDate.of(2026, 3, 5)));
    }

    @Test
    void formatDateHour() {
        assertEquals("2026-03-05T14", GanttUtil.formatDateHour(DATE_TIME));
    }

    @Test
    void parseDateTimeRoundTrip() {
        assertEquals(DATE_TIME, LocalDateTime.from(GanttUtil.parseDateTime(GanttUtil.formatDateTime(DATE_TIME))));
    }

    @Test
    void parseDateRoundTrip() {
        LocalDate date = LocalDate.of(2026, 3, 5);
        assertEquals(date, LocalDate.from(GanttUtil.parseDate(GanttUtil.formatDate(date))));
    }

    @Test
    void parseDateHourRoundTrip() {
        assertEquals(LocalDateTime.of(2026, 3, 5, 14, 0),
                LocalDateTime.from(GanttUtil.parseDateHour(GanttUtil.formatDateHour(DATE_TIME))));
    }

    @Test
    void parseSelectsFormatByLength() {
        assertEquals(DATE_TIME, LocalDateTime.from(GanttUtil.parse("2026-03-05T14:07:09")));
        assertEquals(LocalDateTime.of(2026, 3, 5, 14, 0), LocalDateTime.from(GanttUtil.parse("2026-03-05T14")));
        assertEquals(LocalDate.of(2026, 3, 5), LocalDate.from(GanttUtil.parse("2026-03-05")));
    }

    @Test
    void parseInvalidTextThrows() {
        assertThrows(DateTimeParseException.class, () -> GanttUtil.parse("not-a-date"));
    }

    @Test
    void parseLocalDateTimeIgnoresTrailingCharacters() {
        assertEquals(DATE_TIME, GanttUtil.parseLocalDateTime("2026-03-05T14:07:09"));
        assertEquals(DATE_TIME, GanttUtil.parseLocalDateTime("2026-03-05T14:07:09.123Z"));
    }

    @Test
    void resetTimeToMinTruncatesToHourForHourResolution() {
        assertEquals(LocalDateTime.of(2026, 3, 5, 14, 0), GanttUtil.resetTimeToMin(DATE_TIME, Resolution.Hour));
    }

    @ParameterizedTest
    @EnumSource(value = Resolution.class, names = { "Day", "Week", "Month", "Year" })
    void resetTimeToMinTruncatesToDay(Resolution resolution) {
        assertEquals(LocalDateTime.of(2026, 3, 5, 0, 0), GanttUtil.resetTimeToMin(DATE_TIME, resolution));
    }

    @ParameterizedTest
    @EnumSource(Resolution.class)
    void resetTimeToMinWithNullReturnsNull(Resolution resolution) {
        assertNull(GanttUtil.resetTimeToMin(null, resolution));
    }

    @ParameterizedTest
    @CsvSource({
            // input, exclusive, expected
            "2026-03-05T14:07:09, false, 2026-03-05T14:59:59",
            "2026-03-05T14:00:00, false, 2026-03-05T14:59:59",
            "2026-03-05T14:07:09, true, 2026-03-05T13:59:59",
            "2026-03-05T14:00:00, true, 2026-03-05T13:59:59",
            "2026-03-05T00:00:00, true, 2026-03-04T23:59:59" })
    void resetTimeToMaxForHourResolution(LocalDateTime input, boolean exclusive, LocalDateTime expected) {
        assertEquals(expected, GanttUtil.resetTimeToMax(input, Resolution.Hour, exclusive));
    }

    @ParameterizedTest
    @CsvSource({
            // input, exclusive, expected
            "2026-03-05T14:07:09, false, 2026-03-05T23:59:59",
            "2026-03-05T00:00:00, false, 2026-03-05T23:59:59",
            "2026-03-05T14:07:09, true, 2026-03-04T23:59:59",
            "2026-03-05T00:00:00, true, 2026-03-04T23:59:59",
            "2026-03-01T00:00:00, true, 2026-02-28T23:59:59" })
    void resetTimeToMaxForDayResolution(LocalDateTime input, boolean exclusive, LocalDateTime expected) {
        assertEquals(expected, GanttUtil.resetTimeToMax(input, Resolution.Day, exclusive));
    }

    @ParameterizedTest
    @EnumSource(value = Resolution.class, names = { "Week", "Month", "Year" })
    void resetTimeToMaxUsesDayBoundaryForCoarserResolutions(Resolution resolution) {
        assertEquals(LocalDateTime.of(2026, 3, 5, 23, 59, 59), GanttUtil.resetTimeToMax(DATE_TIME, resolution, false));
    }

    @ParameterizedTest
    @EnumSource(Resolution.class)
    void resetTimeToMaxWithNullReturnsNull(Resolution resolution) {
        assertNull(GanttUtil.resetTimeToMax(null, resolution, false));
        assertNull(GanttUtil.resetTimeToMax(null, resolution, true));
    }
}
