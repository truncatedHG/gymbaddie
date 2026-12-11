package com.example.gymbuddy.ui.admin;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.ClassType;
import com.example.gymbuddy.model.DashboardStats;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.ui.BaseActivity;
import com.example.gymbuddy.ui.ClassArt;


/** Member/trainer counts, enrollments per class type, and class status overview. */
public class AdminDashboardActivity extends BaseActivity {

    private static final int MENU_MANAGE = 2;

    private LinearLayout enrollmentRows;
    private LinearLayout statusRows;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.ADMIN)) return;
        setContentView(R.layout.activity_admin_dashboard);
        setupDashboardTopBar(getString(R.string.title_admin_dashboard));
        enrollmentRows = findViewById(R.id.enrollmentRows);
        statusRows = findViewById(R.id.statusRows);
        findViewById(R.id.buttonManage).setOnClickListener(v -> openManage());
    }

    @Override
    protected void onBuildDashboardMenu(Menu menu) {
        menu.add(Menu.NONE, MENU_MANAGE, 0, R.string.action_manage);
    }

    @Override
    protected boolean onDashboardMenuItem(int itemId) {
        if (itemId == MENU_MANAGE) {
            openManage();
            return true;
        }
        return false;
    }

    private void openManage() {
        startActivity(new Intent(this, AdminManageActivity.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.ADMIN) return;
        DashboardStats stats = repo.getDashboardStats();
        ((TextView) findViewById(R.id.textMemberCount)).setText(String.valueOf(stats.memberCount));
        ((TextView) findViewById(R.id.textTrainerCount)).setText(String.valueOf(stats.trainerCount));

        enrollmentRows.removeAllViews();
        for (ClassType type : ClassType.values()) {
            View row = addRow(enrollmentRows, type.displayName, valueOrZero(stats.enrolledPerType.get(type)));
            ImageView icon = row.findViewById(R.id.statIcon);
            icon.getLayoutParams().width = dp(24);
            icon.getLayoutParams().height = dp(24);
            ClassArt.applyIcon(icon, type);
        }

        int[] statusCounts = new int[ClassStatus.values().length];
        for (GymClass c : repo.getAllClasses()) statusCounts[c.status.ordinal()]++;

        statusRows.removeAllViews();
        for (ClassStatus s : ClassStatus.values()) {
            int count = statusCounts[s.ordinal()];
            if (s == ClassStatus.CANCELLED && count == 0) continue;
            View row = addRow(statusRows, s.label, count);
            ImageView dot = row.findViewById(R.id.statIcon);
            dot.setImageResource(R.drawable.bg_dot);
            dot.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, ClassArt.statusColor(s))));
        }
    }

    private View addRow(LinearLayout parent, String label, int value) {
        View row = getLayoutInflater().inflate(R.layout.item_stat_row, parent, false);
        ((TextView) row.findViewById(R.id.statLabel)).setText(label);
        ((TextView) row.findViewById(R.id.statValue)).setText(String.valueOf(value));
        parent.addView(row);
        return row;
    }

    private static int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
