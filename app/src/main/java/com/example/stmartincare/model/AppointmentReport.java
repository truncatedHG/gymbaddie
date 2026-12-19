package com.example.stmartincare.model;

import java.util.Map;

/** Summary metrics for Admin appointment and queue reports. */
public class AppointmentReport {
    public final String startDate;
    public final String endDate;
    public final int totalAppointments;
    public final int pendingCount;
    public final int acceptedCount;
    public final int declinedCount;
    public final int rescheduledCount;
    public final int cancelledCount;
    public final int noShowVoidedCount;
    public final int erTransferredCount;

    public final int regularCount;
    public final int seniorCitizenCount;
    public final int pwdCount;
    public final int emergencyCount;

    public final int activeQueueCount;
    public final int estimatedQueueWaitMinutes;
    public final Map<String, Integer> countByService;

    public AppointmentReport(String startDate, String endDate, int totalAppointments,
                             int pendingCount, int acceptedCount, int declinedCount,
                             int rescheduledCount, int cancelledCount, int noShowVoidedCount,
                             int erTransferredCount, int regularCount, int seniorCitizenCount,
                             int pwdCount, int emergencyCount, int activeQueueCount,
                             int estimatedQueueWaitMinutes, Map<String, Integer> countByService) {
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalAppointments = totalAppointments;
        this.pendingCount = pendingCount;
        this.acceptedCount = acceptedCount;
        this.declinedCount = declinedCount;
        this.rescheduledCount = rescheduledCount;
        this.cancelledCount = cancelledCount;
        this.noShowVoidedCount = noShowVoidedCount;
        this.erTransferredCount = erTransferredCount;
        this.regularCount = regularCount;
        this.seniorCitizenCount = seniorCitizenCount;
        this.pwdCount = pwdCount;
        this.emergencyCount = emergencyCount;
        this.activeQueueCount = activeQueueCount;
        this.estimatedQueueWaitMinutes = estimatedQueueWaitMinutes;
        this.countByService = countByService;
    }
}
