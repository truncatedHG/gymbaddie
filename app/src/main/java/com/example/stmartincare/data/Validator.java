package com.example.stmartincare.data;

import com.example.stmartincare.model.HospitalRules;

import java.util.regex.Pattern;

/** Pure input validation. Each method returns a user-facing error message, or null when valid. */
public final class Validator {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._]{3,30}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{7,15}$");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");
    private static final Pattern DATE_ISO = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final Pattern TIME_24H = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

    private Validator() {
    }

    public static String fullName(String value) {
        if (isBlank(value)) return "Full name is required.";
        if (value.trim().length() < 2) return "Full name is too short.";
        return null;
    }

    public static String username(String value) {
        if (isBlank(value)) return "Username is required.";
        if (!USERNAME.matcher(value.trim()).matches()) {
            return "Username must be 3-30 characters (letters, numbers, . or _).";
        }
        return null;
    }

    public static String password(String value) {
        if (value == null || value.length() < HospitalRules.MIN_PASSWORD_LENGTH) {
            return "Password must be at least " + HospitalRules.MIN_PASSWORD_LENGTH + " characters.";
        }
        return null;
    }

    public static String phone(String value) {
        if (isBlank(value)) return "Contact number is required.";
        String digits = value.trim().replaceAll("[\\s-]", "");
        if (!PHONE.matcher(digits).matches()) return "Enter a valid phone number.";
        return null;
    }

    public static String emailOptional(String value) {
        if (isBlank(value)) return null;
        if (!EMAIL.matcher(value.trim()).matches()) return "Enter a valid email address.";
        return null;
    }

    public static String serviceName(String value) {
        if (isBlank(value)) return "Service name is required.";
        return null;
    }

    public static String specialty(String value) {
        if (isBlank(value)) return "Specialty is required.";
        return null;
    }

    public static String appointmentDate(String value) {
        if (isBlank(value)) return "Appointment date is required (YYYY-MM-DD).";
        if (!DATE_ISO.matcher(value.trim()).matches()) return "Date must use YYYY-MM-DD format.";
        return null;
    }

    public static String time24h(String value) {
        if (isBlank(value)) return "Time is required (HH:mm).";
        if (!TIME_24H.matcher(value.trim()).matches()) return "Time must use 24-hour HH:mm format.";
        return null;
    }

    public static String dayOfWeek(int day) {
        if (day < 1 || day > 7) return "Day of week must be between 1 (Monday) and 7 (Sunday).";
        return null;
    }

    public static String doctorDailyLimit(int limit) {
        if (limit < HospitalRules.MIN_DOCTOR_DAILY_LIMIT
                || limit > HospitalRules.MAX_DOCTOR_DAILY_LIMIT) {
            return "Daily patient limit must be between "
                    + HospitalRules.MIN_DOCTOR_DAILY_LIMIT + " and "
                    + HospitalRules.MAX_DOCTOR_DAILY_LIMIT + ".";
        }
        return null;
    }

    public static String normalizePhone(String value) {
        return value == null ? "" : value.trim().replaceAll("[\\s-]", "");
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
