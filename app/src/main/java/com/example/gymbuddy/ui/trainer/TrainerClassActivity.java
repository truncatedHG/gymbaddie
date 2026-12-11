package com.example.gymbuddy.ui.trainer;

import android.os.Bundle;
import android.util.SparseBooleanArray;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.appcompat.app.AlertDialog;

import com.example.gymbuddy.model.ClassMember;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.ui.BaseListActivity;
import com.example.gymbuddy.ui.Format;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Shows a class's enrolled members. While the class is Started, the trainer ticks the
 * members who are Present (unticked = Absent) and records the next session.
 */
public class TrainerClassActivity extends BaseListActivity {

    public static final String EXTRA_CLASS_ID = "class_id";

    private long classId;
    private List<ClassMember> members = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.TRAINER)) return;
        classId = getIntent().getLongExtra(EXTRA_CLASS_ID, -1);
        refresh();
    }

    private void refresh() {
        GymClass gymClass = repo.getClass(classId);
        if (gymClass == null || gymClass.trainerId == null || gymClass.trainerId != session.getUserId()) {
            toast("Class not found.");
            finish();
            return;
        }
        setTitle(gymClass.name);
        members = repo.getClassMembers(classId);
        boolean canRecord = gymClass.status == ClassStatus.STARTED;

        StringBuilder info = new StringBuilder(Format.classSummary(gymClass));
        if (gymClass.status == ClassStatus.NOT_STARTED) {
            int needed = GymRules.MIN_MEMBERS_TO_START - gymClass.enrolledCount;
            info.append("\n\nWaiting for ").append(needed).append(" more member(s) before sessions can run.");
        } else if (canRecord) {
            info.append("\n\nTick members who are PRESENT (−").append(GymRules.POINTS_PER_SESSION)
                    .append(" pts each, credited to you). Unticked = Absent.");
        }
        header.setText(info);

        List<String> rows = new ArrayList<>();
        for (ClassMember m : members) {
            rows.add(m.fullName + "  —  " + Format.points(m.points) + " pts  •  attended "
                    + m.sessionsAttended + "/" + gymClass.sessionsCompleted);
        }

        if (canRecord) {
            list.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
            list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_multiple_choice, rows));
            setListTitle("Enrolled members");
            setPrimaryButton("Record session " + (gymClass.sessionsCompleted + 1) + " of "
                    + GymRules.SESSIONS_PER_CLASS, v -> confirmSession());
        } else {
            list.setChoiceMode(ListView.CHOICE_MODE_NONE);
            showRows(rows);
            setListTitle("Enrolled members");
            primaryButton.setVisibility(android.view.View.GONE);
        }
    }

    private void confirmSession() {
        Set<Long> present = new HashSet<>();
        SparseBooleanArray checked = list.getCheckedItemPositions();
        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < members.size(); i++) {
            boolean isPresent = checked.get(i, false);
            if (isPresent) present.add(members.get(i).enrollmentId);
            summary.append(isPresent ? "✔ Present  " : "✘ Absent   ").append(members.get(i).fullName).append('\n');
        }
        summary.append("\nYou will earn ").append(present.size() * GymRules.POINTS_PER_SESSION).append(" points.");

        new AlertDialog.Builder(this)
                .setTitle("Record this session?")
                .setMessage(summary.toString())
                .setPositiveButton("Record", (d, w) -> recordSession(present))
                .setNegativeButton("Back", null)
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
        list.clearChoices();
        refresh();
    }
}
