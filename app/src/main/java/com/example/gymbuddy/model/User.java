package com.example.gymbuddy.model;

/** A member or trainer account stored in SQLite. (The admin is hardcoded, not stored.) */
public class User {
    public final long id;
    public final Role role;
    public final String fullName;
    public final String username;
    public final String phone;
    public final Integer age;
    public final String gender;
    public final String photoPath;
    /** Only set for trainers. */
    public final ClassType specialty;
    public final int points;
    public final boolean active;

    public User(long id, Role role, String fullName, String username, String phone, Integer age,
                String gender, String photoPath, ClassType specialty, int points, boolean active) {
        this.id = id;
        this.role = role;
        this.fullName = fullName;
        this.username = username;
        this.phone = phone;
        this.age = age;
        this.gender = gender;
        this.photoPath = photoPath;
        this.specialty = specialty;
        this.points = points;
        this.active = active;
    }
}
