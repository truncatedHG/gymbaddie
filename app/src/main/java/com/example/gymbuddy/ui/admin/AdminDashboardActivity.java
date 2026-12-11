package com.example.gymbuddy.ui.admin;

import android.content.Intent;
import android.os.Bundle;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.ClassType;
import com.example.gymbuddy.model.DashboardStats;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.ui.BaseListActivity;
import com.example.gymbuddy.ui.Format;

import java.util.ArrayList;
import java.util.List;

/** Member/trainer counts, enrollments per class type, and an overview of class statuses. */
public class AdminDashboardActivity extends BaseListActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.ADMIN)) return;
        setPrimaryButton(getString(R.string.action_manage_trainers),
                v -> startActivity(new Intent(this, AdminTrainersActivity.class)));
        setSecondaryButton(getString(R.string.action_manage_classes),
                v -> startActivity(new Intent(this, AdminClassesActivity.class)));
        setListTitle("Class statuses");
    }

    @Override
    protected boolean showLogout() {
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.ADMIN) return;
        DashboardStats stats = repo.getDashboardStats();
        StringBuilder sb = new StringBuilder()
                .append("Registered members: ").append(stats.memberCount)
                .append("\nActive trainers: ").append(stats.trainerCount)
                .append("\n\nMembers enrolled per class:");
        for (ClassType type : ClassType.values()) {
            sb.append("\n  ").append(type.displayName).append(": ").append(stats.enrolledPerType.get(type));
        }
        header.setText(sb);

        List<String> rows = new ArrayList<>();
        for (GymClass c : repo.getAllClasses()) rows.add(Format.classSummary(c));
        showRows(rows);
    }
}
