package com.example.gymbuddy.model;

import java.util.Map;

public class DashboardStats {
    public final int memberCount;
    public final int trainerCount;
    /** Members currently enrolled (active enrollments) per class type. */
    public final Map<ClassType, Integer> enrolledPerType;

    public DashboardStats(int memberCount, int trainerCount, Map<ClassType, Integer> enrolledPerType) {
        this.memberCount = memberCount;
        this.trainerCount = trainerCount;
        this.enrolledPerType = enrolledPerType;
    }
}
