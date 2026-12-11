package com.example.gymbuddy.ui;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.DrawableRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.gymbuddy.R;
import com.example.gymbuddy.data.GymRepository;
import com.example.gymbuddy.data.SessionManager;
import com.example.gymbuddy.model.Role;

/** Shared plumbing: repository/session access, edge-to-edge insets, top bar, role guard and logout. */
public abstract class BaseActivity extends AppCompatActivity {

    private static final int MENU_LOGOUT = 1;

    protected GymRepository repo;
    protected SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // The app is dark-only, so always use light system bar icons.
        EdgeToEdge.enable(this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT));
        super.onCreate(savedInstanceState);
        repo = GymRepository.get(this);
        session = new SessionManager(this);
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        // Keep content clear of the status bar, navigation bar and keyboard.
        View content = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    // ---------------------------------------------------------------------------------
    // Top bar (layout/view_top_bar.xml)
    // ---------------------------------------------------------------------------------

    /** Top bar with a back arrow that closes this screen. */
    protected void setupTopBar(CharSequence title) {
        setTopBarTitle(title);
        ImageButton start = findViewById(R.id.topBarStart);
        start.setImageResource(R.drawable.ic_arrow_back);
        start.setContentDescription(getString(R.string.action_back));
        start.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    /** Top bar for a role's home screen: the start icon opens a menu with Log out. */
    protected void setupDashboardTopBar(CharSequence title) {
        setTopBarTitle(title);
        ImageButton start = findViewById(R.id.topBarStart);
        start.setImageResource(R.drawable.ic_menu);
        start.setContentDescription(getString(R.string.action_menu));
        start.setOnClickListener(this::showDashboardMenu);
    }

    protected void setTopBarTitle(CharSequence title) {
        TextView titleView = findViewById(R.id.topBarTitle);
        titleView.setText(title);
        setTitle(title);
    }

    protected void setTopBarEnd(@DrawableRes int icon, CharSequence description, View.OnClickListener onClick) {
        ImageButton end = findViewById(R.id.topBarEnd);
        end.setImageResource(icon);
        end.setContentDescription(description);
        end.setOnClickListener(onClick);
        end.setVisibility(View.VISIBLE);
    }

    private void showDashboardMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        onBuildDashboardMenu(popup.getMenu());
        popup.getMenu().add(Menu.NONE, MENU_LOGOUT, 100, R.string.action_logout);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_LOGOUT) {
                logout();
                return true;
            }
            return onDashboardMenuItem(item.getItemId());
        });
        popup.show();
    }

    /** Add screen-specific entries (order &lt; 100) above Log out. */
    protected void onBuildDashboardMenu(Menu menu) {
    }

    protected boolean onDashboardMenuItem(int itemId) {
        return false;
    }

    // ---------------------------------------------------------------------------------

    /** Redirects to login unless the logged-in user has {@code role}. Call at the top of onCreate. */
    protected boolean requireRole(Role role) {
        if (session.getRole() == role) return true;
        goToLogin();
        return false;
    }

    protected void logout() {
        session.logout();
        goToLogin();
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
