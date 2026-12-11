package com.example.gymbuddy.ui.member;

import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;
import com.example.gymbuddy.ui.BaseListActivity;
import com.example.gymbuddy.ui.Format;

import java.util.ArrayList;
import java.util.List;

/** Lists classes with their point costs; tapping one shows details and an Enroll button. */
public class ClassBrowseActivity extends BaseListActivity {

    private List<GymClass> classes = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.MEMBER)) return;
        list.setOnItemClickListener((parent, view, position, id) -> showDetails(classes.get(position)));
        refresh();
    }

    private void refresh() {
        User member = repo.getUser(session.getUserId());
        header.setText("Your balance: " + Format.points(member == null ? 0 : member.points) + " credit points"
                + "\nEach attended session costs " + GymRules.POINTS_PER_SESSION + " points ("
                + GymRules.SESSIONS_PER_CLASS + " sessions per class).");

        classes = repo.getAvailableClasses();
        List<String> rows = new ArrayList<>();
        for (GymClass c : classes) rows.add(Format.classSummary(c));
        showRows(rows);
    }

    private void showDetails(GymClass gymClass) {
        String message = gymClass.description
                + "\n\nEnrollment cost: " + Format.points(gymClass.cost()) + " points"
                + "\nTrainer: " + Format.trainer(gymClass.trainerName) + " (auto-assigned)"
                + "\nStatus: " + gymClass.status.label
                + "\nMembers enrolled: " + gymClass.enrolledCount
                + " (minimum " + GymRules.MIN_MEMBERS_TO_START + " to start)";
        new AlertDialog.Builder(this)
                .setTitle(gymClass.name)
                .setMessage(message)
                .setPositiveButton(R.string.action_enroll, (d, w) -> enroll(gymClass))
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    private void enroll(GymClass gymClass) {
        Result<Integer> result = repo.enroll(session.getUserId(), gymClass.id);
        if (!result.isOk()) {
            toast(result.error);
            return;
        }
        toast("Enrolled in " + gymClass.name + ". New balance: " + Format.points(result.value) + " points.");
        refresh();
    }
}
