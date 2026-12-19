package com.example.stmartincare.model;

/** Outpatient record in St. Martin Maternity & Pediatric Hospital. */
public class Patient {
    public final long id;
    public final Long userId;
    public final String fullName;
    public final String phone;
    public final String email;
    public final String address;
    public final String dateOfBirth;
    public final boolean isPwd;
    public final boolean isSeniorCitizen;
    public final boolean active;
    public final long createdAt;

    public Patient(long id, Long userId, String fullName, String phone, String email,
                   String address, String dateOfBirth, boolean isPwd,
                   boolean isSeniorCitizen, boolean active, long createdAt) {
        this.id = id;
        this.userId = userId;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.dateOfBirth = dateOfBirth;
        this.isPwd = isPwd;
        this.isSeniorCitizen = isSeniorCitizen;
        this.active = active;
        this.createdAt = createdAt;
    }

    /** Default queue priority derived from patient flags. */
    public QueuePriority defaultPriority() {
        if (isPwd) return QueuePriority.PWD;
        if (isSeniorCitizen) return QueuePriority.SENIOR_CITIZEN;
        return QueuePriority.REGULAR;
    }
}
