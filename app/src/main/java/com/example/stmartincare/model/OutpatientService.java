package com.example.stmartincare.model;

/** Outpatient specialty or service offered at St. Martin Maternity & Pediatric Hospital. */
public class OutpatientService {
    public final long id;
    public final String name;
    public final String department;
    public final String description;
    public final int avgDurationMinutes;
    public final boolean active;
    public final long createdAt;

    public OutpatientService(long id, String name, String department, String description,
                             int avgDurationMinutes, boolean active, long createdAt) {
        this.id = id;
        this.name = name;
        this.department = department;
        this.description = description;
        this.avgDurationMinutes = avgDurationMinutes;
        this.active = active;
        this.createdAt = createdAt;
    }
}
