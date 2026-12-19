package com.example.stmartincare.ui;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.stmartincare.R;
import com.example.stmartincare.data.HospitalRepository;
import com.example.stmartincare.data.SessionManager;

/** Shared dashboard shell with header, subtitle, scrollable action list, and logout button. */
public abstract class BaseDashboardActivity extends AppCompatActivity {

    protected HospitalRepository repo;
    protected SessionManager session;
    private TextView headerTitle;
    private TextView headerSubtitle;
    private ViewGroup actionsContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_dashboard);
        ViewGroup dashboardRoot = findViewById(R.id.dashboardRoot);
        int initialLeft = dashboardRoot.getPaddingLeft();
        int initialTop = dashboardRoot.getPaddingTop();
        int initialRight = dashboardRoot.getPaddingRight();
        int initialBottom = dashboardRoot.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(dashboardRoot, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(initialLeft + systemBars.left, initialTop + systemBars.top,
                    initialRight + systemBars.right, initialBottom + systemBars.bottom);
            return windowInsets;
        });
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), dashboardRoot);
        insetsController.setAppearanceLightStatusBars(true);
        insetsController.setAppearanceLightNavigationBars(true);
        repo = HospitalRepository.get(this);
        session = new SessionManager(this);

        headerTitle = findViewById(R.id.tvHeaderTitle);
        headerSubtitle = findViewById(R.id.tvHeaderSubtitle);
        actionsContainer = findViewById(R.id.actionsContainer);

        findViewById(R.id.btnLogout).setOnClickListener(v -> UiHelpers.logout(this));
        findViewById(R.id.navHome).setOnClickListener(v -> {
            ((ScrollView) findViewById(R.id.dashboardScroll)).smoothScrollTo(0, 0);
            onNavHome();
        });
        findViewById(R.id.navServices).setOnClickListener(v -> onNavServices());
        findViewById(R.id.navAppointments).setOnClickListener(v -> onNavAppointments());
        findViewById(R.id.navNotifications).setOnClickListener(v -> onNavNotifications());
        findViewById(R.id.navMore).setOnClickListener(v -> onNavMore());
        setupDashboard();
    }

    protected abstract void setupDashboard();

    protected void onNavHome() { }
    protected void onNavServices() { }
    protected void onNavAppointments() { }
    protected void onNavNotifications() { }
    protected void onNavMore() { }

    protected void setHeader(String title, String subtitle) {
        headerTitle.setText(title);
        headerSubtitle.setText(subtitle);
    }

    protected void clearActions() {
        actionsContainer.removeAllViews();
    }

    protected void addAction(String label, Runnable onClick) {
        actionsContainer.addView(UiHelpers.makeActionButton(this, label, onClick));
    }
}
