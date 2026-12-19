package com.example.stmartincare.model;

/** A doctor's recurring clinic schedule slot (OPD hours: 06:00-17:00). */
public class DoctorSchedule {
    public final long id;
    public final long doctorId;
    public final String doctorName;
    public final String specialty;
    public final long serviceId;
    public final String serviceName;
    /** 1 = Monday, ..., 7 = Sunday. */
    public final int dayOfWeek;
    /** 24-hour format "HH:mm". */
    public final String startTime;
    /** 24-hour format "HH:mm". */
    public final String endTime;
    public final boolean byAppointment;
    public final String room;
    public final boolean active;
    public final String notes;

    public DoctorSchedule(long id, long doctorId, String doctorName, String specialty,
                          long serviceId, String serviceName, int dayOfWeek,
                          String startTime, String endTime, boolean byAppointment,
                          String room, boolean active, String notes) {
        this.id = id;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.specialty = specialty;
        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.byAppointment = byAppointment;
        this.room = room;
        this.active = active;
        this.notes = notes;
    }

    public String dayLabel() {
        switch (dayOfWeek) {
            case 1: return "Monday";
            case 2: return "Tuesday";
            case 3: return "Wednesday";
            case 4: return "Thursday";
            case 5: return "Friday";
            case 6: return "Saturday";
            case 7: return "Sunday";
            default: return "Unknown";
        }
    }
}
