package com.example.stmartincare.model;

/** Authenticated account (patient, staff, or doctor; admin is built-in). */
public class User {
    public final long id;
    public final Role role;
    public final String fullName;
    public final String username;
    public final String phone;
    public final String email;
    public final Long linkedDoctorId;
    public final Long linkedPatientId;
    public final boolean active;
    public final long createdAt;

    public User(long id, Role role, String fullName, String username, String phone, String email,
                Long linkedDoctorId, Long linkedPatientId, boolean active, long createdAt) {
        this.id = id;
        this.role = role;
        this.fullName = fullName;
        this.username = username;
        this.phone = phone;
        this.email = email;
        this.linkedDoctorId = linkedDoctorId;
        this.linkedPatientId = linkedPatientId;
        this.active = active;
        this.createdAt = createdAt;
    }
}
