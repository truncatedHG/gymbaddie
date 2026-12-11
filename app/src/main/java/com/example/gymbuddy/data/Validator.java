package com.example.gymbuddy.data;

import com.example.gymbuddy.model.GymRules;

import java.util.regex.Pattern;

/** Pure input validation. Each method returns a user-facing error, or null when valid. */
public final class Validator {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._]{3,30}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{7,15}$");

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
        if (value == null || value.length() < GymRules.MIN_PASSWORD_LENGTH) {
            return "Password must be at least " + GymRules.MIN_PASSWORD_LENGTH + " characters.";
        }
        return null;
    }

    public static String phone(String value) {
        if (isBlank(value)) return "Phone number is required.";
        String digits = value.trim().replaceAll("[\\s-]", "");
        if (!PHONE.matcher(digits).matches()) return "Enter a valid phone number.";
        return null;
    }

    /** Validates the age text from the form; returns an error or null. */
    public static String age(String value) {
        if (isBlank(value)) return "Age is required.";
        int age;
        try {
            age = Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return "Age must be a number.";
        }
        if (age < GymRules.MIN_MEMBER_AGE) return "You must be at least " + GymRules.MIN_MEMBER_AGE + " years old.";
        if (age > GymRules.MAX_MEMBER_AGE) return "Enter a valid age.";
        return null;
    }

    public static String className(String value) {
        if (isBlank(value)) return "Class name is required.";
        return null;
    }

    public static String normalizePhone(String value) {
        return value.trim().replaceAll("[\\s-]", "");
    }

    static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
