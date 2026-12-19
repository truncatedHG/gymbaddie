package com.example.stmartincare.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stmartincare.R;
import com.example.stmartincare.data.HospitalRepository;
import com.example.stmartincare.data.SessionManager;
import com.example.stmartincare.model.Result;

/** Entry screen for Patients, Staff, Doctors, and Admin. */
public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        if (session.isLoggedIn()) {
            UiHelpers.routeByRole(this, session.getRole());
            finish();
            return;
        }

        setContentView(R.layout.activity_login);
        UiHelpers.configureAuthScreen(this, findViewById(R.id.authRoot));
        HospitalRepository repo = HospitalRepository.get(this);

        EditText etUser = findViewById(R.id.etUsername);
        EditText etPass = findViewById(R.id.etPassword);

        findViewById(R.id.btnLogin).setOnClickListener(v -> {
            String u = etUser.getText().toString();
            String p = etPass.getText().toString();
            Result<HospitalRepository.LoginResult> res = repo.login(u, p);
            if (!res.isOk()) {
                UiHelpers.toast(this, res.error);
                return;
            }
            HospitalRepository.LoginResult lr = res.value;
            session.login(lr.role, lr.userId, lr.doctorId, lr.patientId);
            UiHelpers.routeByRole(this, lr.role);
            finish();
        });

        findViewById(R.id.btnGoRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        findViewById(R.id.btnGuestGuide).setOnClickListener(v ->
                UiHelpers.showBookingGuideDialog(this));
    }
}
