package com.example.gymbuddy.ui.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.Spinner;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.ClassType;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.ui.AccountFormActivity;

/** Admin-only trainer creation: name, unique username, password, specialty, optional photo. */
public class AddTrainerActivity extends AccountFormActivity {

    private Spinner specialty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireRole(Role.ADMIN)) return;
        setupTopBar(getString(R.string.title_add_trainer));
        findViewById(R.id.memberFields).setVisibility(View.GONE);
        findViewById(R.id.trainerFields).setVisibility(View.VISIBLE);
        specialty = findViewById(R.id.spinnerSpecialty);
        bindSpinner(specialty, ClassType.specialties());
        submit.setText(R.string.action_create_trainer);
    }

    @Override
    protected void onSubmit() {
        ClassType type = ClassType.values()[specialty.getSelectedItemPosition()];
        Result<Long> result = repo.createTrainer(text(fullName), text(username), text(password), type, photoPath);
        if (!result.isOk()) {
            toast(result.error);
            return;
        }
        toast("Trainer account created.");
        finish();
    }
}
