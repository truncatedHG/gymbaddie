package com.example.stmartincare.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.stmartincare.model.Role;

/** Remembers the active signed-in user and role across app restarts. */
public class SessionManager {

    private static final String PREFS = "stmartincare_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_ROLE = "role";
    private static final String KEY_DOCTOR_ID = "doctor_id";
    private static final String KEY_PATIENT_ID = "patient_id";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void login(Role role, long userId, Long doctorId, Long patientId) {
        SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_ROLE, role.name())
                .putLong(KEY_USER_ID, userId);
        if (doctorId != null) editor.putLong(KEY_DOCTOR_ID, doctorId);
        else editor.remove(KEY_DOCTOR_ID);
        if (patientId != null) editor.putLong(KEY_PATIENT_ID, patientId);
        else editor.remove(KEY_PATIENT_ID);
        editor.apply();
    }

    public void logout() {
        prefs.edit().clear().apply();
    }

    public Role getRole() {
        String role = prefs.getString(KEY_ROLE, null);
        return role == null ? null : Role.valueOf(role);
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1);
    }

    public long getDoctorId() {
        return prefs.getLong(KEY_DOCTOR_ID, -1);
    }

    public long getPatientId() {
        return prefs.getLong(KEY_PATIENT_ID, -1);
    }

    public boolean isLoggedIn() {
        return getRole() != null;
    }
}
