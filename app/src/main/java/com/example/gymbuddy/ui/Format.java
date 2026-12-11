package com.example.gymbuddy.ui;

import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.GymRules;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

/** Small text helpers shared by the screens. */
public final class Format {

    private Format() {
    }

    public static String points(int points) {
        return String.format(Locale.getDefault(), "%,d", points);
    }

    public static String dateTime(long millis) {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(millis));
    }

    public static String trainer(String trainerName) {
        return trainerName == null ? "Unassigned" : trainerName;
    }

    /** Multi-line summary of a class used in several lists. */
    public static String classSummary(GymClass c) {
        return c.name + " (" + c.type.displayName + ")"
                + "\nCost: " + points(c.cost()) + " pts  •  Trainer: " + trainer(c.trainerName)
                + "\nStatus: " + c.status.label
                + "  •  Members: " + c.enrolledCount
                + "  •  Sessions: " + c.sessionsCompleted + "/" + GymRules.SESSIONS_PER_CLASS;
    }
}
