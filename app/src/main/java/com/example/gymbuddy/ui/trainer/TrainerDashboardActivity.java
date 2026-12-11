package com.example.gymbuddy.ui.trainer;

import android.content.Intent;
import android.os.Bundle;

import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;
import com.example.gymbuddy.ui.BaseListActivity;
import com.example.gymbuddy.ui.Format;

import java.util.ArrayList;
import java.util.List;

/** Trainer's points balance and auto-assigned classes. */
public class TrainerDashboardActivity extends BaseListActivity {

    private List<GymClass> classes = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.TRAINER)) return;
        setListTitle("My assigned classes (tap to manage)");
        list.setOnItemClickListener((parent, view, position, id) -> {
            Intent intent = new Intent(this, TrainerClassActivity.class);
            intent.putExtra(TrainerClassActivity.EXTRA_CLASS_ID, classes.get(position).id);
            startActivity(intent);
        });
    }

    @Override
    protected boolean showLogout() {
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.getRole() != Role.TRAINER) return;
        User trainer = repo.getUser(session.getUserId());
        if (trainer == null || !trainer.active) {
            toast("This account is no longer active.");
            session.logout();
            goToLogin();
            return;
        }
        header.setText("Welcome, " + trainer.fullName
                + "\nSpecialty: " + trainer.specialty.specialty
                + "\nCredit points earned: " + Format.points(trainer.points));

        classes = repo.getTrainerClasses(trainer.id);
        List<String> rows = new ArrayList<>();
        for (GymClass c : classes) rows.add(Format.classSummary(c));
        showRows(rows);
    }
}
