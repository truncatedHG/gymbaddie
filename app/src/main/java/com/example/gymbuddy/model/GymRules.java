package com.example.gymbuddy.model;

/** Fixed business rules from the GymBuddy specification. */
public final class GymRules {

    public static final String ADMIN_USERNAME = "admin";
    public static final String ADMIN_PASSWORD = "p@sword";

    public static final int MEMBER_STARTING_POINTS = 6000;
    public static final int TRAINER_STARTING_POINTS = 0;

    public static final int SESSIONS_PER_CLASS = 6;
    public static final int POINTS_PER_SESSION = 10;
    public static final int MIN_MEMBERS_TO_START = 3;

    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int MIN_MEMBER_AGE = 18;
    public static final int MAX_MEMBER_AGE = 120;

    private GymRules() {
    }
}
