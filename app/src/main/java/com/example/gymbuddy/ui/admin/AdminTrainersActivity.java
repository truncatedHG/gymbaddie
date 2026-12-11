package com.example.gymbuddy.ui.admin;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;
import com.example.gymbuddy.ui.BaseListActivity;
import com.example.gymbuddy.ui.Format;

import java.util.ArrayList;
import java.util.List;

/** Lists trainers; tap one to deactivate/reactivate it. */
public class AdminTrainersActivity extends BaseListActivity {

    private List<User> trainers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.ADMIN)) return;
        setPrimaryButton(getString(R.string.action_add_trainer),
                v -> startActivity(new Intent(this, AddTrainerActivity.class)));
        setListTitle("Trainers (tap to activate/deactivate)");
        list.setOnItemClickListener((parent, view, position, id) -> confirmToggle(trainers.get(position)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        trainers = repo.getTrainers();
        header.setText("Total trainers: " + trainers.size());
        List<String> rows = new ArrayList<>();
        for (User t : trainers) {
            rows.add(t.fullName + " (@" + t.username + ")"
                    + "\n" + t.specialty.specialty + "  •  " + Format.points(t.points) + " pts"
                    + "  •  " + (t.active ? "Active" : "DEACTIVATED"));
        }
        showRows(rows);
    }

    private void confirmToggle(User trainer) {
        boolean activate = !trainer.active;
        String message = activate
                ? "Reactivate " + trainer.fullName + "? They will be able to log in again."
                : "Deactivate " + trainer.fullName + "? They won't be able to log in, and their running "
                + "classes will be reassigned to another " + trainer.specialty.specialty + " trainer if one exists.";
        new AlertDialog.Builder(this)
                .setTitle(activate ? R.string.action_activate : R.string.action_deactivate)
                .setMessage(message)
                .setPositiveButton(activate ? R.string.action_activate : R.string.action_deactivate, (d, w) -> {
                    Result<Void> result = repo.setTrainerActive(trainer.id, activate);
                    if (!result.isOk()) toast(result.error);
                    refresh();
                })
                .setNegativeButton(R.string.action_close, null)
                .show();
    }
}
