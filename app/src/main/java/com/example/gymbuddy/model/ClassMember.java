package com.example.gymbuddy.model;

/** A member enrolled in a class, as seen by the class's trainer. */
public class ClassMember {
    public final long enrollmentId;
    public final long memberId;
    public final String fullName;
    public final int points;
    public final int sessionsAttended;
    public final Enrollment.Status status;

    public ClassMember(long enrollmentId, long memberId, String fullName, int points,
                       int sessionsAttended, Enrollment.Status status) {
        this.enrollmentId = enrollmentId;
        this.memberId = memberId;
        this.fullName = fullName;
        this.points = points;
        this.sessionsAttended = sessionsAttended;
        this.status = status;
    }
}
