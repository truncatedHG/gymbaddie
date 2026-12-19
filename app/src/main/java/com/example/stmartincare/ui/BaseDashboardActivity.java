package com.example.stmartincare.ui;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stmartincare.R;
import com.example.stmartincare.data.HospitalRepository;
import com.example.stmartincare.data.SessionManager;

/** Shared dashboard shell with header, subtitle, scrollable action list, and logout button. */
public abstract class BaseDashboardActivity extends AppCompatActivity {

    protected HospitalRepository repo;
    protected SessionManager session;
    private TextView headerTitle;
    private TextView headerSubtitle;
    private LinearLayout actionsContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        repo = HospitalRepository.get(this);
        session = new SessionManager(this);

        headerTitle = findViewById(R.id.tvHeaderTitle);
        headerSubtitle = findViewById(R.id.tvHeaderSubtitle);
        actionsContainer = findViewById(R.id.actionsContainer);

        findViewById(R.id.btnLogout).setOnClickListener(v -> UiHelpers.logout(this));
        setupDashboard();
    }

    protected abstract void setupDashboard();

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
