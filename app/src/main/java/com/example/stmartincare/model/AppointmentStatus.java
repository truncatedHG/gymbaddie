package com.example.stmartincare.model;

/**
 * Lifecycle status of an outpatient appointment request.
 * Core patient-facing statuses: pending, accepted, declined, rescheduled, cancelled.
 * Operational statuses: NO_SHOW (voided from queue) and ER_TRANSFER (directed/transferred to ER).
 */
public enum AppointmentStatus {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    DECLINED("Declined"),
    RESCHEDULED("Rescheduled"),
    CANCELLED("Cancelled"),
    NO_SHOW("No-show (Voided)"),
    ER_TRANSFER("Transferred to ER");

    public final String label;

    AppointmentStatus(String label) {
        this.label = label;
    }

    /** True when the appointment still occupies a doctor's daily slot. */
    public boolean occupiesSlot() {
        return this == PENDING || this == ACCEPTED || this == RESCHEDULED;
    }

    /** True when the appointment is still active in the outpatient queue. */
    public boolean isActiveInQueue() {
        return this == PENDING || this == ACCEPTED || this == RESCHEDULED;
    }

    /** True when the patient may cancel the request. */
    public boolean canCancel() {
        return this == PENDING || this == ACCEPTED || this == RESCHEDULED;
    }

    /** True when staff/admin can accept, decline, or reschedule the request. */
    public boolean canProcess() {
        return this == PENDING || this == RESCHEDULED;
    }
}
