package com.example.gymbuddy.ui.member;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.AttendanceRecord;
import com.example.gymbuddy.model.Enrollment;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;
import com.example.gymbuddy.ui.BaseListActivity;
import com.example.gymbuddy.ui.Format;

import java.util.ArrayList;
import java.util.List;

/** Points balance, current enrollments with session progress, and attendance history. */
public class MemberDashboardActivity extends BaseListActivity {

    private List<Enrollment> enrollments = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.MEMBER)) return;

        setPrimaryButton(getString(R.string.action_browse_classes),
                v -> startActivity(new Intent(this, ClassBrowseActivity.class)));
        setListTitle("My enrollments (tap for attendance)");
        list.setOnItemClickListener((parent, view, position, id) ->
                showAttendance(enrollments.get(position)));
    }

    @Override
    protected boolean showLogout() {
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.MEMBER) return;
        User member = repo.getUser(session.getUserId());
        if (member == null) {
            session.logout();
            goToLogin();
            return;
        }
        enrollments = repo.getMemberEnrollments(member.id);

        int active = 0;
        for (Enrollment e : enrollments) if (e.status == Enrollment.Status.ACTIVE) active++;
        header.setText("Welcome, " + member.fullName
                + "\nCredit points: " + Format.points(member.points)
                + "\nActive enrollments: " + active);

        List<String> rows = new ArrayList<>();
        for (Enrollment e : enrollments) {
            rows.add(e.className + " (" + e.classType.displayName + ")"
                    + "\nEnrollment: " + e.status.name().charAt(0) + e.status.name().substring(1).toLowerCase()
                    + "  •  Class: " + e.classStatus.label
                    + "\nTrainer: " + Format.trainer(e.trainerName)
                    + "\nSessions attended: " + e.sessionsAttended + "  •  Class progress: "
                    + e.classSessionsCompleted + "/" + GymRules.SESSIONS_PER_CLASS);
        }
        showRows(rows);
    }

    private void showAttendance(Enrollment enrollment) {
        List<AttendanceRecord> records = repo.getAttendance(enrollment.id);
        StringBuilder sb = new StringBuilder();
        if (records.isEmpty()) {
            sb.append("No sessions recorded yet.");
        } else {
            for (AttendanceRecord r : records) {
                sb.append("Session ").append(r.sessionNumber).append(": ")
                        .append(r.present ? "Present (−" + GymRules.POINTS_PER_SESSION + " pts)" : "Absent")
                        .append("\n   ").append(Format.dateTime(r.markedAt)).append('\n');
            }
            sb.append("\nAttended ").append(enrollment.sessionsAttended).append(" of ")
                    .append(records.size()).append(" sessions held.");
        }
        new AlertDialog.Builder(this)
                .setTitle(enrollment.className + " — attendance")
                .setMessage(sb.toString())
                .setPositiveButton(R.string.action_close, null)
                .show();
    }
}
