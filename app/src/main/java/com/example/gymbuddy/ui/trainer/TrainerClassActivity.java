package com.example.gymbuddy.ui.trainer;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.ClassMember;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.Enrollment;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.ui.BaseActivity;
import com.example.gymbuddy.ui.ClassArt;
import com.example.gymbuddy.ui.Format;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * A class's enrolled members. While the class is Started, the trainer marks each active
 * member Present or Absent and records the next session.
 */
public class TrainerClassActivity extends BaseActivity {

    public static final String EXTRA_CLASS_ID = "class_id";

    private long classId;
    private LinearLayout memberContainer;
    /** Attendance toggles for active members, keyed by member. */
    private final Map<ClassMember, MaterialButtonToggleGroup> toggles = new LinkedHashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.TRAINER)) return;
        setContentView(R.layout.activity_trainer_class);
        setupTopBar(getString(R.string.title_class_session));
        classId = getIntent().getLongExtra(EXTRA_CLASS_ID, -1);
        memberContainer = findViewById(R.id.memberContainer);

        String points = String.valueOf(GymRules.POINTS_PER_SESSION);
        ((TextView) findViewById(R.id.infoNote).findViewById(R.id.noteText)).setText(Format.highlight(this,
                getString(R.string.note_trainer_points, GymRules.POINTS_PER_SESSION), points));
        refresh();
    }

    private void refresh() {
        GymClass gymClass = repo.getClass(classId);
        if (gymClass == null || gymClass.trainerId == null || gymClass.trainerId != session.getUserId()) {
            toast("Class not found.");
            finish();
            return;
        }
        setTopBarTitle(gymClass.name);
        boolean canRecord = gymClass.status == ClassStatus.STARTED;

        ClassArt.apply(findViewById(R.id.imageClass), gymClass.type);
        ClassArt.styleStatusChip(findViewById(R.id.textStatus), gymClass.status);
        ((TextView) findViewById(R.id.textProgress)).setText(getString(R.string.progress_value,
                gymClass.sessionsCompleted, GymRules.SESSIONS_PER_CLASS));
        LinearProgressIndicator progress = findViewById(R.id.progressClass);
        progress.setMax(GymRules.SESSIONS_PER_CLASS);
        progress.setProgress(gymClass.sessionsCompleted);
        ((TextView) findViewById(R.id.textMembers)).setText(
                getString(R.string.enrolled_value, gymClass.enrolledCount));

        TextView hint = findViewById(R.id.textHint);
        String hintText = null;
        if (gymClass.status == ClassStatus.NOT_STARTED) {
            int needed = GymRules.MIN_MEMBERS_TO_START - gymClass.enrolledCount;
            hintText = "Waiting for " + needed + " more member(s) before sessions can run.";
        } else if (gymClass.status == ClassStatus.COMPLETED) {
            hintText = "All " + GymRules.SESSIONS_PER_CLASS + " sessions are finished.";
        } else if (gymClass.status == ClassStatus.CANCELLED) {
            hintText = "This class has been cancelled.";
        }
        hint.setText(hintText);
        hint.setVisibility(hintText == null ? View.GONE : View.VISIBLE);

        toggles.clear();
        memberContainer.removeAllViews();
        for (ClassMember m : repo.getClassMembers(classId)) {
            View row = getLayoutInflater().inflate(R.layout.item_attendance_mark, memberContainer, false);
            ((TextView) row.findViewById(R.id.textMemberName)).setText(m.fullName);
            ((TextView) row.findViewById(R.id.textMemberInfo)).setText(Format.points(m.points)
                    + " pts  •  attended " + m.sessionsAttended + "/" + gymClass.sessionsCompleted);

            MaterialButtonToggleGroup toggle = row.findViewById(R.id.toggleAttendance);
            boolean markable = canRecord && m.status == Enrollment.Status.ACTIVE;
            if (markable) {
                toggle.check(R.id.buttonPresent);
                toggles.put(m, toggle);
            } else {
                toggle.setVisibility(View.GONE);
            }
            memberContainer.addView(row);
        }
        if (memberContainer.getChildCount() == 0) {
            TextView empty = new TextView(this);
            empty.setTextAppearance(R.style.TextAppearance_GymBuddy_Body);
            empty.setText(R.string.empty_members);
            memberContainer.addView(empty);
        }

        Button record = findViewById(R.id.buttonRecord);
        if (canRecord) {
            record.setVisibility(View.VISIBLE);
            record.setText("Record session " + (gymClass.sessionsCompleted + 1) + " of "
                    + GymRules.SESSIONS_PER_CLASS);
            record.setOnClickListener(v -> confirmSession());
        } else {
            record.setVisibility(View.GONE);
        }
    }

    private void confirmSession() {
        Set<Long> present = new HashSet<>();
        StringBuilder summary = new StringBuilder();
        for (Map.Entry<ClassMember, MaterialButtonToggleGroup> entry : toggles.entrySet()) {
            ClassMember m = entry.getKey();
            boolean isPresent = entry.getValue().getCheckedButtonId() == R.id.buttonPresent;
            if (isPresent) present.add(m.enrollmentId);
            summary.append(isPresent ? "✔ Present  " : "✘ Absent   ").append(m.fullName).append('\n');
        }
        summary.append("\nYou will earn ").append(present.size() * GymRules.POINTS_PER_SESSION).append(" points.");

        new AlertDialog.Builder(this)
                .setTitle("Record this session?")
                .setMessage(summary.toString())
                .setPositiveButton("Record", (d, w) -> recordSession(present))
                .setNegativeButton(R.string.action_back, null)
                .show();
    }

    private void recordSession(Set<Long> present) {
        Result<Integer> result = repo.recordSession(session.getUserId(), classId, present);
        if (!result.isOk()) {
            toast(result.error);
            return;
        }
        String message = "Session " + result.value + " recorded.";
        if (result.value >= GymRules.SESSIONS_PER_CLASS) message += " Class completed!";
        toast(message);
        refresh();
    }
}
