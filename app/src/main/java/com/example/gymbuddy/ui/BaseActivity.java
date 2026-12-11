package com.example.gymbuddy.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gymbuddy.data.GymRepository;
import com.example.gymbuddy.data.SessionManager;
import com.example.gymbuddy.model.Role;

/** Shared plumbing: repository/session access, inset handling, role guard and logout menu. */
public abstract class BaseActivity extends AppCompatActivity {

    private static final int MENU_LOGOUT = 1;

    protected GymRepository repo;
    protected SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repo = GymRepository.get(this);
        session = new SessionManager(this);
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        // Keep content clear of the navigation bar (the action bar already handles the top).
        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });
    }

    /** Redirects to login unless the logged-in user has {@code role}. Call at the top of onCreate. */
    protected boolean requireRole(Role role) {
        if (session.getRole() == role) return true;
        goToLogin();
        return false;
    }

    /** Whether to show the Log out menu item. Dashboards override this. */
    protected boolean showLogout() {
        return false;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (showLogout()) menu.add(Menu.NONE, MENU_LOGOUT, Menu.NONE, "Log out");
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_LOGOUT) {
            session.logout();
            goToLogin();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    protected void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    protected void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
