package com.example.stmartincare.model;

/**
 * Business rules and constants for St. Martin Maternity & Pediatric Hospital
 * Outpatient Appointment and Service Availability System.
 */
public final class HospitalRules {

    public static final String HOSPITAL_NAME = "St. Martin Maternity & Pediatric Hospital";
    public static final String HOSPITAL_LOCATION = "Noveleta, Cavite";
    public static final String APP_NAME = "St. Martin Care";

    /** Out-Patient Department (OPD) operating hours: 6:00 AM to 5:00 PM. */
    public static final int OPD_OPEN_HOUR = 6;
    public static final int OPD_CLOSE_HOUR = 17;
    public static final String OPD_OPEN_TIME = "06:00";
    public static final String OPD_CLOSE_TIME = "17:00";

    /** Doctor daily patient capacity defaults and bounds. */
    public static final int DEFAULT_DOCTOR_DAILY_LIMIT = 20;
    public static final int MIN_DOCTOR_DAILY_LIMIT = 1;
    public static final int MAX_DOCTOR_DAILY_LIMIT = 100;

    /** Authentication rules. */
    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final String ADMIN_USERNAME = "admin";
    public static final String ADMIN_PASSWORD = "admin123";

    /** Estimated average minutes per outpatient consultation for wait-time estimates. */
    public static final int DEFAULT_CONSULTATION_MINUTES = 15;

    /** Standard disclaimer required by the project scope for the rule-based assistant. */
    public static final String ASSISTANT_DISCLAIMER =
            "Note: This rule-based scheduling assistant only helps with booking and emergency routing. "
                    + "It does not provide medical advice or replace healthcare professionals.";

    public static final String ER_DIRECTIVE =
            "EMERGENCY NOTICE: Based on your description, please do not wait for an outpatient appointment. "
                    + "Proceed immediately to the St. Martin Maternity & Pediatric Hospital Emergency Room (ER) "
                    + "or call local emergency services.";

    private HospitalRules() {
    }
}
