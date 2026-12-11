package com.example.gymbuddy.model;

public class AttendanceRecord {
    public final int sessionNumber;
    public final boolean present;
    public final long markedAt;

    public AttendanceRecord(int sessionNumber, boolean present, long markedAt) {
        this.sessionNumber = sessionNumber;
        this.present = present;
        this.markedAt = markedAt;
    }
}
