package com.samr.xxgk.utils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class WorkDayUtils {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final LocalTime WORK_START_TIME = LocalTime.of(8, 0);
    private static final LocalTime WORK_END_TIME = LocalTime.of(17, 0);

    public static LocalDate getNextWorkDay(LocalDate date) {
        if (date == null) {
            date = LocalDate.now();
        }

        LocalTime currentTime = LocalTime.now();
        int skipDays = 1;
        if (currentTime.isBefore(WORK_START_TIME) || currentTime.isAfter(WORK_END_TIME)) {
            skipDays = 2;
        }

        LocalDate targetDate = date.plusDays(skipDays);
        while (!isWorkDay(targetDate)) {
            targetDate = targetDate.plusDays(1);
        }
        return targetDate;
    }

    public static boolean isWorkDay(LocalDate date) {
        if (date == null) {
            return false;
        }
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY;
    }

    public static LocalDate getNextWorkDay(LocalDate date, boolean checkWorkTime) {
        if (date == null) {
            date = LocalDate.now();
        }

        int skipDays = 1;
        if (checkWorkTime) {
            LocalTime currentTime = LocalTime.now();
            if (currentTime.isBefore(WORK_START_TIME) || currentTime.isAfter(WORK_END_TIME)) {
                skipDays = 2;
            }
        }

        LocalDate targetDate = date.plusDays(skipDays);
        while (!isWorkDay(targetDate)) {
            targetDate = targetDate.plusDays(1);
        }
        return targetDate;
    }
}