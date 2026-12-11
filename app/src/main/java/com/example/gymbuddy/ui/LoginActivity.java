package com.example.gymbuddy.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import com.example.gymbuddy.R;
import com.example.gymbuddy.data.GymRepository;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.ui.admin.AdminDashboardActivity;
import com.example.gymbuddy.ui.member.MemberDashboardActivity;
import com.example.gymbuddy.ui.trainer.TrainerDashboardActivity;

public class LoginActivity extends BaseActivity {

    private EditText username;
    private EditText password;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Already logged in? Skip straight to the right dashboard.
        if (session.getRole() != null) {
            openDashboard(session.getRole());
            return;
        }

        setContentView(R.layout.activity_login);
        username = findViewById(R.id.inputUsername);
        password = findViewById(R.id.inputPassword);
        Button login = findViewById(R.id.buttonLogin);
        Button register = findViewById(R.id.buttonGoRegister);

        login.setOnClickListener(v -> attemptLogin());
        register.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        Result<GymRepository.LoginResult> result =
                repo.login(username.getText().toString(), password.getText().toString());
        if (!result.isOk()) {
            toast(result.error);
            return;
        }
        session.login(result.value.role, result.value.userId);
        openDashboard(result.value.role);
    }

    private void openDashboard(Role role) {
        Class<?> target;
        switch (role) {
            case ADMIN:
                target = AdminDashboardActivity.class;
                break;
            case TRAINER:
                target = TrainerDashboardActivity.class;
                break;
            default:
                target = MemberDashboardActivity.class;
                break;
        }
        startActivity(new Intent(this, target));
        finish();
    }
}
