package com.example.stmartincare.model;

/** Queue priority levels. Higher rank is served earlier in the outpatient queue. */
public enum QueuePriority {
    REGULAR(0, "Regular"),
    SENIOR_CITIZEN(1, "Senior Citizen"),
    PWD(2, "PWD"),
    EMERGENCY(3, "Emergency / ER");

    public final int rank;
    public final String label;

    QueuePriority(int rank, String label) {
        this.rank = rank;
        this.label = label;
    }

    public boolean isPriorityLane() {
        return rank > REGULAR.rank;
    }
}
