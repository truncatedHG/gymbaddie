package com.example.gymbuddy.model;

public enum ClassStatus {
    /** Fewer than {@link GymRules#MIN_MEMBERS_TO_START} members enrolled. */
    NOT_STARTED("Not Started"),
    /** Enough members enrolled; sessions can run. */
    STARTED("Started"),
    /** All {@link GymRules#SESSIONS_PER_CLASS} sessions finished. */
    COMPLETED("Completed"),
    /** Cancelled by the admin; enrollment fees were refunded. */
    CANCELLED("Cancelled");

    public final String label;

    ClassStatus(String label) {
        this.label = label;
    }

    /** Derives a class's status from its counters (cancellation is tracked separately). */
    public static ClassStatus derive(boolean cancelled, int sessionsCompleted, int activeMembers) {
        if (cancelled) return CANCELLED;
        if (sessionsCompleted >= GymRules.SESSIONS_PER_CLASS) return COMPLETED;
        if (sessionsCompleted > 0 || activeMembers >= GymRules.MIN_MEMBERS_TO_START) return STARTED;
        return NOT_STARTED;
    }
}
