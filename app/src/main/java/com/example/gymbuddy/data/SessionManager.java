package com.example.gymbuddy.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.gymbuddy.model.Role;

/** Remembers who is logged in. */
public class SessionManager {

    private static final String PREFS = "gymbuddy_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_ROLE = "role";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void login(Role role, long userId) {
        prefs.edit().putString(KEY_ROLE, role.name()).putLong(KEY_USER_ID, userId).apply();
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
}
