package com.example.gymbuddy.model;

/**
 * The three class types offered by the gym. Each type has a fixed enrollment cost and
 * maps 1:1 to a trainer specialty, which is how trainers are auto-assigned.
 */
public enum ClassType {
    YOGA("Yoga", 2900, "Hatha Yoga",
            "Hatha Yoga focuses on physical postures (asanas) and breathing techniques "
                    + "(pranayama) to align the body and mind. This class is designed to improve "
                    + "flexibility, balance, and core strength while promoting relaxation. "
                    + "Practitioners often hold poses for several breaths, allowing time to perfect "
                    + "alignment and connect with their breath. It is a fundamental practice suitable "
                    + "for all levels, providing a foundation for other yoga styles."),
    BOXING("Boxing", 4500, "Boxing Fundamentals",
            "This introductory course covers the essential building blocks of boxing, prioritizing "
                    + "proper form and technique. Participants will learn basic stance, footwork, and "
                    + "core punches, including the jab, cross, hook, and uppercut. The class emphasizes "
                    + "defensive movements and shadow boxing to build muscle memory and coordination. "
                    + "It is a high-energy workout that improves cardiovascular health and upper body "
                    + "strength in a safe and supportive environment."),
    ZUMBA("Zumba", 2500, "Zumba Fitness",
            "Zumba is a vibrant, high-energy fitness program that combines Latin and international "
                    + "music with dance moves. It incorporates interval training, alternating fast and "
                    + "slow rhythms to maximize calorie burn and improve cardiovascular fitness. The "
                    + "choreography is designed to be easy to follow, making it accessible to dancers "
                    + "of all levels. It feels more like a dance party than a workout, fostering a fun "
                    + "and motivating atmosphere.");

    public final String displayName;
    public final int enrollmentCost;
    /** The trainer specialty (dropdown value) that teaches this class type. */
    public final String specialty;
    public final String defaultDescription;

    ClassType(String displayName, int enrollmentCost, String specialty, String defaultDescription) {
        this.displayName = displayName;
        this.enrollmentCost = enrollmentCost;
        this.specialty = specialty;
        this.defaultDescription = defaultDescription;
    }

    public static String[] specialties() {
        ClassType[] values = values();
        String[] result = new String[values.length];
        for (int i = 0; i < values.length; i++) result[i] = values[i].specialty;
        return result;
    }

    public static String[] displayNames() {
        ClassType[] values = values();
        String[] result = new String[values.length];
        for (int i = 0; i < values.length; i++) result[i] = values[i].displayName;
        return result;
    }

    public static ClassType fromDbValue(String value) {
        return value == null ? null : valueOf(value);
    }
}
