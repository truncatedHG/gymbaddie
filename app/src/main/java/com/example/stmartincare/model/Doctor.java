package com.example.stmartincare.model;

/** Doctor profile with configurable daily patient capacity. */
public class Doctor {
    public final long id;
    public final Long userId;
    public final String fullName;
    public final String specialty;
    public final String licenseNumber;
    public final String phone;
    public final int dailyPatientLimit;
    public final boolean active;
    public final long createdAt;

    public Doctor(long id, Long userId, String fullName, String specialty, String licenseNumber,
                  String phone, int dailyPatientLimit, boolean active, long createdAt) {
        this.id = id;
        this.userId = userId;
        this.fullName = fullName;
        this.specialty = specialty;
        this.licenseNumber = licenseNumber;
        this.phone = phone;
        this.dailyPatientLimit = dailyPatientLimit;
        this.active = active;
        this.createdAt = createdAt;
    }
}
