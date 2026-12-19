package com.example.stmartincare.model;

/** Outpatient appointment request with assigned queue number and tracking status. */
public class Appointment {
    public final long id;
    public final String queueNumber;
    public final int queueSequence;
    public final long patientId;
    public final String patientName;
    public final String patientPhone;
    public final long serviceId;
    public final String serviceName;
    public final long doctorId;
    public final String doctorName;
    public final Long scheduleId;
    /** Date in ISO format "yyyy-MM-dd". */
    public final String appointmentDate;
    /** Preferred time in 24-hour format "HH:mm". */
    public final String preferredTime;
    public final AppointmentStatus status;
    public final QueuePriority priority;
    public final String reason;
    public final String notes;
    public final boolean emergencyFlag;
    public final long createdAt;
    public final long updatedAt;

    public Appointment(long id, String queueNumber, int queueSequence, long patientId,
                       String patientName, String patientPhone, long serviceId,
                       String serviceName, long doctorId, String doctorName,
                       Long scheduleId, String appointmentDate, String preferredTime,
                       AppointmentStatus status, QueuePriority priority, String reason,
                       String notes, boolean emergencyFlag, long createdAt, long updatedAt) {
        this.id = id;
        this.queueNumber = queueNumber;
        this.queueSequence = queueSequence;
        this.patientId = patientId;
        this.patientName = patientName;
        this.patientPhone = patientPhone;
        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.scheduleId = scheduleId;
        this.appointmentDate = appointmentDate;
        this.preferredTime = preferredTime;
        this.status = status;
        this.priority = priority;
        this.reason = reason;
        this.notes = notes;
        this.emergencyFlag = emergencyFlag;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
}
