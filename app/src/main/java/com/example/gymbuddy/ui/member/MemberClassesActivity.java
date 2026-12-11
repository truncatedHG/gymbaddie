package com.example.gymbuddy.ui.member;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.AttendanceRecord;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.Enrollment;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.ui.ClassArt;
import com.example.gymbuddy.ui.Format;

import java.util.ArrayList;
import java.util.List;

/**
 * "My Classes": each enrollment with its progress and attendance history.
 * "History" mode: every attendance record across all classes, newest first.
 */
public class MemberClassesActivity extends MemberTabActivity {

    private static final String EXTRA_HISTORY = "history";

    public static Intent intent(Context context, boolean history) {
        return new Intent(context, MemberClassesActivity.class).putExtra(EXTRA_HISTORY, history);
    }

    /** An attendance record paired with the class it belongs to. */
    private static final class HistoryItem {
        final Enrollment enrollment;
        final AttendanceRecord record;

        HistoryItem(Enrollment enrollment, AttendanceRecord record) {
            this.enrollment = enrollment;
            this.record = record;
        }
    }

    private boolean historyMode;
    private LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.MEMBER)) return;
        setContentView(R.layout.activity_member_classes);
        historyMode = getIntent().getBooleanExtra(EXTRA_HISTORY, false);
        setupTopBar(getString(historyMode ? R.string.title_history : R.string.title_my_classes));
        setupBottomNav(historyMode ? R.id.nav_history : R.id.nav_my_classes);
        container = findViewById(R.id.contentContainer);

        TextView note = findViewById(R.id.infoNote).findViewById(R.id.noteText);
        note.setText(Format.highlight(this,
                getString(R.string.note_points_per_session, GymRules.POINTS_PER_SESSION),
                String.valueOf(GymRules.POINTS_PER_SESSION)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.MEMBER) return;
        container.removeAllViews();
        List<Enrollment> enrollments = repo.getMemberEnrollments(session.getUserId());
        if (historyMode) {
            renderHistory(enrollments);
        } else {
            renderClasses(enrollments);
        }
    }

    private void renderClasses(List<Enrollment> enrollments) {
        if (enrollments.isEmpty()) {
            addEmpty(getString(R.string.empty_enrollments));
            return;
        }
        for (Enrollment e : enrollments) {
            container.addView(EnrollmentCards.create(container, e, true));
            addSectionTitle(getString(R.string.section_attendance_history));
            List<AttendanceRecord> records = repo.getAttendance(e.id);
            if (records.isEmpty()) addEmpty(getString(R.string.empty_attendance));
            for (AttendanceRecord r : records) addAttendanceRow("Session " + r.sessionNumber, r);
            container.addView(new View(this), new LinearLayout.LayoutParams(1, dp(16)));
        }
    }

    private void renderHistory(List<Enrollment> enrollments) {
        List<HistoryItem> items = new ArrayList<>();
        for (Enrollment e : enrollments) {
            for (AttendanceRecord r : repo.getAttendance(e.id)) items.add(new HistoryItem(e, r));
        }
        items.sort((a, b) -> Long.compare(b.record.markedAt, a.record.markedAt));
        addSectionTitle(getString(R.string.section_attendance_history));
        if (items.isEmpty()) {
            addEmpty(getString(R.string.empty_attendance));
            return;
        }
        for (HistoryItem item : items) {
            addAttendanceRow(item.enrollment.className + " · Session " + item.record.sessionNumber, item.record);
        }
    }

    private void addAttendanceRow(String label, AttendanceRecord r) {
        View row = getLayoutInflater().inflate(R.layout.item_attendance, container, false);
        ((TextView) row.findViewById(R.id.textSession)).setText(label);
        ((TextView) row.findViewById(R.id.textDate)).setText(Format.dateTime(r.markedAt)
                + (r.present ? "  •  −" + GymRules.POINTS_PER_SESSION + " pts" : ""));
        TextView result = row.findViewById(R.id.textResult);
        // Reuse status colors: green for Present, red for Absent.
        ClassArt.styleStatusChip(result, r.present ? ClassStatus.STARTED : ClassStatus.CANCELLED);
        result.setText(r.present ? R.string.action_present : R.string.action_absent);
        container.addView(row);
    }

    private void addSectionTitle(String title) {
        TextView view = new TextView(this);
        view.setTextAppearance(R.style.TextAppearance_GymBuddy_Section);
        view.setText(title);
        view.setPadding(0, dp(8), 0, dp(8));
        container.addView(view);
    }

    private void addEmpty(String text) {
        TextView view = new TextView(this);
        view.setTextAppearance(R.style.TextAppearance_GymBuddy_Body);
        view.setText(text);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, dp(12), 0, dp(12));
        container.addView(view, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
