package com.example.gymbuddy.model;

/** A member's enrollment in a class, joined with the class info needed for the dashboard. */
public class Enrollment {

    public enum Status { ACTIVE, COMPLETED, CANCELLED }

    public final long id;
    public final long classId;
    public final String className;
    public final ClassType classType;
    public final String trainerName;
    public final Status status;
    public final int pointsPaid;
    public final int sessionsAttended;
    public final int classSessionsCompleted;
    public final ClassStatus classStatus;
    public final long enrolledAt;

    public Enrollment(long id, long classId, String className, ClassType classType,
                      String trainerName, Status status, int pointsPaid, int sessionsAttended,
                      int classSessionsCompleted, ClassStatus classStatus, long enrolledAt) {
        this.id = id;
        this.classId = classId;
        this.className = className;
        this.classType = classType;
        this.trainerName = trainerName;
        this.status = status;
        this.pointsPaid = pointsPaid;
        this.sessionsAttended = sessionsAttended;
        this.classSessionsCompleted = classSessionsCompleted;
        this.classStatus = classStatus;
        this.enrolledAt = enrolledAt;
    }
}
