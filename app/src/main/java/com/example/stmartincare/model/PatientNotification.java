package com.example.stmartincare.model;

/** Notification issued to a patient on status updates, schedule changes, or ER transfers. */
public class PatientNotification {
    public static final String TYPE_STATUS_UPDATE = "STATUS_UPDATE";
    public static final String TYPE_SCHEDULE_CHANGE = "SCHEDULE_CHANGE";
    public static final String TYPE_QUEUE_PRIORITY = "QUEUE_PRIORITY";
    public static final String TYPE_ER_TRANSFER = "ER_TRANSFER";
    public static final String TYPE_NO_SHOW_VOID = "NO_SHOW_VOID";

    public final long id;
    public final long patientId;
    public final Long appointmentId;
    public final String title;
    public final String message;
    public final String type;
    public final boolean isRead;
    public final long createdAt;

    public PatientNotification(long id, long patientId, Long appointmentId, String title,
                               String message, String type, boolean isRead, long createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.appointmentId = appointmentId;
        this.title = title;
        this.message = message;
        this.type = type;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }
}
