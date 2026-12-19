package com.example.stmartincare.model;

/** Ordered view of an appointment in the daily outpatient queue. */
public class QueueEntry {
    public final int position;
    public final long appointmentId;
    public final String queueNumber;
    public final int queueSequence;
    public final long patientId;
    public final String patientName;
    public final String patientPhone;
    public final String serviceName;
    public final String doctorName;
    public final String appointmentDate;
    public final String preferredTime;
    public final AppointmentStatus status;
    public final QueuePriority priority;
    public final boolean emergencyFlag;

    public QueueEntry(int position, long appointmentId, String queueNumber, int queueSequence,
                      long patientId, String patientName, String patientPhone,
                      String serviceName, String doctorName, String appointmentDate,
                      String preferredTime, AppointmentStatus status, QueuePriority priority,
                      boolean emergencyFlag) {
        this.position = position;
        this.appointmentId = appointmentId;
        this.queueNumber = queueNumber;
        this.queueSequence = queueSequence;
        this.patientId = patientId;
        this.patientName = patientName;
        this.patientPhone = patientPhone;
        this.serviceName = serviceName;
        this.doctorName = doctorName;
        this.appointmentDate = appointmentDate;
        this.preferredTime = preferredTime;
        this.status = status;
        this.priority = priority;
        this.emergencyFlag = emergencyFlag;
    }
}
