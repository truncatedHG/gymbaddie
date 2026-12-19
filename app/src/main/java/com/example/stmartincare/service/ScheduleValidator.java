package com.example.stmartincare.service;

import com.example.stmartincare.data.Validator;
import com.example.stmartincare.model.HospitalRules;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Pure Java automated schedule validation engine.
 * Cross-references requests against OPD operating hours (06:00-17:00),
 * doctor clinic hours, overlaps, and daily patient capacity limits.
 */
public final class ScheduleValidator {

    private ScheduleValidator() {
    }

    /** Parses "HH:mm" into minutes since midnight, or -1 if invalid. */
    public static int toMinutes(String time24h) {
        if (Validator.time24h(time24h) != null) return -1;
        String[] parts = time24h.trim().split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    /** True when start &lt; end and both are valid 24-hour times. */
    public static boolean isValidTimeRange(String startTime, String endTime) {
        int start = toMinutes(startTime);
        int end = toMinutes(endTime);
        return start >= 0 && end >= 0 && start < end;
    }

    /** True when the time range falls within OPD operating hours (06:00 to 17:00). */
    public static boolean isWithinOpdHours(String startTime, String endTime) {
        if (!isValidTimeRange(startTime, endTime)) return false;
        int start = toMinutes(startTime);
        int end = toMinutes(endTime);
        int open = HospitalRules.OPD_OPEN_HOUR * 60;
        int close = HospitalRules.OPD_CLOSE_HOUR * 60;
        return start >= open && end <= close;
    }

    /** True when a single preferred appointment time falls within a clinic schedule slot. */
    public static boolean isTimeWithinSlot(String preferredTime, String slotStart, String slotEnd) {
        int pref = toMinutes(preferredTime);
        int start = toMinutes(slotStart);
        int end = toMinutes(slotEnd);
        if (pref < 0 || start < 0 || end < 0) return false;
        return pref >= start && pref < end;
    }

    /** True when two half-open intervals [startA, endA) and [startB, endB) overlap. */
    public static boolean timesOverlap(String startA, String endA, String startB, String endB) {
        int a1 = toMinutes(startA);
        int a2 = toMinutes(endA);
        int b1 = toMinutes(startB);
        int b2 = toMinutes(endB);
        if (a1 < 0 || a2 < 0 || b1 < 0 || b2 < 0) return false;
        return a1 < b2 && b1 < a2;
    }

    /**
     * Converts ISO date "yyyy-MM-dd" to day-of-week where 1 = Monday, ..., 7 = Sunday.
     * Returns -1 if the date string is invalid.
     */
    public static int dayOfWeekFromDate(String isoDate) {
        if (Validator.appointmentDate(isoDate) != null) return -1;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        sdf.setLenient(false);
        try {
            Date date = sdf.parse(isoDate.trim());
            if (date == null) return -1;
            Calendar cal = Calendar.getInstance();
            cal.setTime(date);
            int javaDay = cal.get(Calendar.DAY_OF_WEEK); // Sun=1, Mon=2..Sat=7
            return javaDay == Calendar.SUNDAY ? 7 : javaDay - 1;
        } catch (ParseException e) {
            return -1;
        }
    }

    /** Validates whether a doctor has remaining capacity on a given day. */
    public static String validateCapacity(int activeCount, int dailyLimit) {
        if (activeCount >= dailyLimit) {
            return "This doctor has reached the daily patient limit (" + dailyLimit + ").";
        }
        return null;
    }
}
