package com.example.gymbuddy.ui;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Spinner;

import com.example.gymbuddy.R;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.model.Result;

/** Member self-registration. */
public class RegisterActivity extends AccountFormActivity {

    private static final String[] GENDERS = {"Prefer not to say", "Male", "Female", "Other"};

    private EditText phone;
    private EditText age;
    private Spinner gender;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupTopBar(getString(R.string.title_register));
        phone = findViewById(R.id.inputPhone);
        age = findViewById(R.id.inputAge);
        gender = findViewById(R.id.spinnerGender);
        bindSpinner(gender, GENDERS);
        submit.setText(R.string.action_register);
    }

    @Override
    protected void onSubmit() {
        String selectedGender = gender.getSelectedItemPosition() == 0 ? null : (String) gender.getSelectedItem();
        Result<Long> result = repo.registerMember(text(fullName), text(username), text(password),
                text(phone), text(age), selectedGender, photoPath);
        if (!result.isOk()) {
            toast(result.error);
            return;
        }
        toast("Registration successful! You received " + GymRules.MEMBER_STARTING_POINTS
                + " credit points. Please log in.");
        finish();
    }
}
