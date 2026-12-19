package com.example.stmartincare.ui;

import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stmartincare.R;
import com.example.stmartincare.data.HospitalRepository;
import com.example.stmartincare.data.SessionManager;
import com.example.stmartincare.model.Result;
import com.example.stmartincare.model.Role;

/** Self-registration form for outpatient patients. */
public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        UiHelpers.configureAuthScreen(this, findViewById(R.id.authRoot));

        HospitalRepository repo = HospitalRepository.get(this);
        SessionManager session = new SessionManager(this);

        EditText etName = findViewById(R.id.etFullName);
        EditText etUser = findViewById(R.id.etUsername);
        EditText etPass = findViewById(R.id.etPassword);
        EditText etPhone = findViewById(R.id.etPhone);
        EditText etEmail = findViewById(R.id.etEmail);
        EditText etAddress = findViewById(R.id.etAddress);
        CheckBox cbPwd = findViewById(R.id.cbPwd);
        CheckBox cbSenior = findViewById(R.id.cbSenior);

        findViewById(R.id.btnGoLogin).setOnClickListener(v -> finish());

        findViewById(R.id.btnRegister).setOnClickListener(v -> {
            String username = etUser.getText().toString();
            String password = etPass.getText().toString();
            Result<Long> reg = repo.registerPatient(
                    etName.getText().toString(),
                    username,
                    password,
                    etPhone.getText().toString(),
                    etEmail.getText().toString(),
                    etAddress.getText().toString(),
                    null,
                    cbPwd.isChecked(),
                    cbSenior.isChecked());
            if (!reg.isOk()) {
                UiHelpers.toast(this, reg.error);
                return;
            }
            Result<HospitalRepository.LoginResult> login = repo.login(username, password);
            if (login.isOk()) {
                session.login(Role.PATIENT, login.value.userId, null, login.value.patientId);
                UiHelpers.routeByRole(this, Role.PATIENT);
                finish();
            } else {
                UiHelpers.toast(this, "Account created. Please sign in.");
                finish();
            }
        });
    }
}
