package com.example.stmartincare.ui;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stmartincare.R;
import com.example.stmartincare.data.HospitalRepository;

/**
 * Minimal launcher shell for St. Martin Care while development focuses on the backend.
 * Initializes the centralized SQLite database and displays seeded availability counts.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        HospitalRepository repo = HospitalRepository.get(this);
        int services = repo.getActiveServices().size();
        int doctors = repo.getActiveDoctors().size();
        int schedules = repo.getAllSchedules().size();

        TextView status = findViewById(R.id.tvBackendStatus);
        status.setText("Backend ready\n"
                + services + " outpatient services · "
                + doctors + " doctors · "
                + schedules + " clinic schedules");
    }
}
