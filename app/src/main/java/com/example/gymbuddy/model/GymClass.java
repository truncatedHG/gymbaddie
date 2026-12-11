package com.example.gymbuddy.model;

public class GymClass {
    public final long id;
    public final String name;
    public final ClassType type;
    public final String description;
    /** Null when no active trainer with the matching specialty exists. */
    public final Long trainerId;
    public final String trainerName;
    public final int sessionsCompleted;
    public final ClassStatus status;
    /** Members with an ACTIVE or COMPLETED enrollment in this class. */
    public final int enrolledCount;

    public GymClass(long id, String name, ClassType type, String description, Long trainerId,
                    String trainerName, int sessionsCompleted, ClassStatus status, int enrolledCount) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.description = description;
        this.trainerId = trainerId;
        this.trainerName = trainerName;
        this.sessionsCompleted = sessionsCompleted;
        this.status = status;
        this.enrolledCount = enrolledCount;
    }

    public int cost() {
        return type.enrollmentCost;
    }
}
