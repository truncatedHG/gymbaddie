package com.example.stmartincare.ui;

import android.app.AlertDialog;
import android.text.InputType;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;

import com.example.stmartincare.R;
import com.example.stmartincare.data.HospitalRepository;
import com.example.stmartincare.model.Appointment;
import com.example.stmartincare.model.Doctor;
import com.example.stmartincare.model.DoctorSchedule;
import com.example.stmartincare.model.OutpatientService;
import com.example.stmartincare.model.Patient;
import com.example.stmartincare.model.PatientNotification;
import com.example.stmartincare.model.Result;

import java.util.ArrayList;
import java.util.List;

/** Patient Portal UI covering browsing, booking, queue tracking, guide/ER check, and notifications. */
public class PatientDashboardActivity extends BaseDashboardActivity {

    @Override
    protected void setupDashboard() {
        long patientId = session.getPatientId();
        Patient p = patientId > 0 ? repo.getPatientById(patientId) : null;
        String name = p != null ? p.fullName : "Patient";
        setHeader("Welcome, " + name, "Patient Portal · OPD 06:00 - 17:00");

        clearActions();
        addAction("Browse Outpatient Services", this::showServices);
        addAction("Browse Doctor Schedules", this::showSchedules);
        addAction("Submit Appointment Request", this::showBookingForm);
        addAction("Track Request by Queue #", this::showTrackDialog);
        addAction("My Appointments & Cancel", this::showMyAppointments);
        addAction("Booking Guide & ER Check", () -> UiHelpers.showBookingGuideDialog(this));
        addAction("My Notifications", this::showNotifications);

        findViewById(R.id.btnViewAllUpdates).setOnClickListener(v -> showNotifications());
        findViewById(R.id.cardErNotice).setOnClickListener(v -> UiHelpers.showBookingGuideDialog(this));
    }

    @Override protected void onNavServices() { showServices(); }
    @Override protected void onNavAppointments() { showMyAppointments(); }
    @Override protected void onNavNotifications() { showNotifications(); }
    @Override protected void onNavMore() { UiHelpers.showBookingGuideDialog(this); }

    private void showServices() {
        List<OutpatientService> list = repo.getActiveServices();
        StringBuilder sb = new StringBuilder();
        for (OutpatientService s : list) {
            sb.append("• ").append(s.name).append(" (").append(s.department).append(")\n");
            if (s.description != null) sb.append("  ").append(s.description).append("\n");
            sb.append("  Est. duration: ").append(s.avgDurationMinutes).append(" mins\n\n");
        }
        UiHelpers.alert(this, "Outpatient Services (" + list.size() + ")",
                sb.length() == 0 ? "No active services." : sb.toString());
    }

    private void showSchedules() {
        List<DoctorSchedule> list = repo.getAllSchedules();
        StringBuilder sb = new StringBuilder();
        for (DoctorSchedule s : list) {
            if (!s.active) continue;
            sb.append("• ").append(s.doctorName).append(" — ").append(s.serviceName).append("\n")
                    .append("  ").append(s.dayLabel()).append(" · ")
                    .append(s.startTime).append(" - ").append(s.endTime)
                    .append(s.byAppointment ? " (By appointment)" : "")
                    .append(s.room != null ? " · " + s.room : "")
                    .append("\n\n");
        }
        UiHelpers.alert(this, "Doctor Schedules",
                sb.length() == 0 ? "No active schedules." : sb.toString());
    }

    private void showBookingForm() {
        List<OutpatientService> services = repo.getActiveServices();
        List<Doctor> doctors = repo.getActiveDoctors();
        if (services.isEmpty() || doctors.isEmpty()) {
            UiHelpers.toast(this, "No services or doctors available.");
            return;
        }

        Patient current = session.getPatientId() > 0 ? repo.getPatientById(session.getPatientId()) : null;
        LinearLayout form = UiHelpers.makeForm(this);

        EditText etName = UiHelpers.makeEditText(this, "Full name", InputType.TYPE_CLASS_TEXT);
        EditText etPhone = UiHelpers.makeEditText(this, "Contact number", InputType.TYPE_CLASS_PHONE);
        EditText etEmail = UiHelpers.makeEditText(this, "Email (optional)", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        if (current != null) {
            etName.setText(current.fullName);
            etPhone.setText(current.phone);
            if (current.email != null) etEmail.setText(current.email);
        }

        List<String> svcLabels = new ArrayList<>();
        for (OutpatientService s : services) svcLabels.add(s.name);
        Spinner spService = UiHelpers.makeSpinner(this, svcLabels);

        List<String> docLabels = new ArrayList<>();
        for (Doctor d : doctors) docLabels.add(d.fullName + " (" + d.specialty + ")");
        Spinner spDoctor = UiHelpers.makeSpinner(this, docLabels);

        EditText etDate = UiHelpers.makeEditText(this, "Date (YYYY-MM-DD)", InputType.TYPE_CLASS_TEXT);
        etDate.setText(UiHelpers.todayIso());
        EditText etTime = UiHelpers.makeEditText(this, "Preferred time (HH:mm)", InputType.TYPE_CLASS_TEXT);
        etTime.setText("09:00");
        EditText etReason = UiHelpers.makeEditText(this, "Reason / symptoms", InputType.TYPE_CLASS_TEXT);

        CheckBox cbPwd = new CheckBox(this);
        cbPwd.setText("PWD priority");
        cbPwd.setChecked(current != null && current.isPwd);
        CheckBox cbSenior = new CheckBox(this);
        cbSenior.setText("Senior Citizen priority");
        cbSenior.setChecked(current != null && current.isSeniorCitizen);

        form.addView(UiHelpers.makeLabel(this, "Patient details"));
        form.addView(etName);
        form.addView(etPhone);
        form.addView(etEmail);
        form.addView(UiHelpers.makeLabel(this, "Outpatient service"));
        form.addView(spService);
        form.addView(UiHelpers.makeLabel(this, "Doctor"));
        form.addView(spDoctor);
        form.addView(UiHelpers.makeLabel(this, "Schedule preference (OPD 06:00-17:00)"));
        form.addView(etDate);
        form.addView(etTime);
        form.addView(etReason);
        form.addView(cbPwd);
        form.addView(cbSenior);

        new AlertDialog.Builder(this)
                .setTitle("Submit Appointment Request")
                .setView(UiHelpers.scrollWrap(this, form))
                .setPositiveButton("Submit", (d, w) -> {
                    OutpatientService svc = services.get(spService.getSelectedItemPosition());
                    Doctor doc = doctors.get(spDoctor.getSelectedItemPosition());
                    Long patientId = session.getPatientId() > 0 ? session.getPatientId() : null;

                    Result<HospitalRepository.SubmissionResult> res = repo.submitAppointmentRequest(
                            patientId,
                            etName.getText().toString(),
                            etPhone.getText().toString(),
                            etEmail.getText().toString(),
                            svc.id, doc.id, null,
                            etDate.getText().toString(),
                            etTime.getText().toString(),
                            etReason.getText().toString(),
                            cbPwd.isChecked(),
                            cbSenior.isChecked());
                    if (!res.isOk()) {
                        UiHelpers.toast(this, res.error);
                        return;
                    }
                    if (res.value.assistantResponse.isEmergency) {
                        UiHelpers.showEmergencyAlert(this, res.value.assistantResponse.message);
                        return;
                    }
                    Appointment a = res.value.appointment;
                    UiHelpers.alert(this, "Request Submitted!",
                            "Queue Number: " + a.queueNumber
                                    + "\nStatus: " + a.status.label
                                    + "\nPriority: " + a.priority.label
                                    + "\nService: " + a.serviceName
                                    + "\nDoctor: " + a.doctorName
                                    + "\nDate/Time: " + a.appointmentDate + " " + a.preferredTime
                                    + "\n\nKeep your queue number to track status updates.");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showTrackDialog() {
        UiHelpers.promptText(this, "Track by Queue Number", "e.g. Q-20261219-001", "", q -> {
            Appointment a = repo.trackAppointmentByQueueNumber(q);
            if (a == null) {
                UiHelpers.alert(this, "Not Found", "No appointment found for queue #: " + q);
                return;
            }
            UiHelpers.alert(this, "Queue # " + a.queueNumber,
                    "Status: " + a.status.label
                            + "\nPriority: " + a.priority.label
                            + "\nPatient: " + a.patientName
                            + "\nService: " + a.serviceName
                            + "\nDoctor: " + a.doctorName
                            + "\nDate/Time: " + a.appointmentDate + " " + a.preferredTime
                            + (a.notes != null ? "\nNotes: " + a.notes : ""));
        });
    }

    private void showMyAppointments() {
        long patientId = session.getPatientId();
        List<Appointment> list = patientId > 0 ? repo.getAppointmentsForPatient(patientId) : new ArrayList<>();
        if (list.isEmpty()) {
            UiHelpers.alert(this, "My Appointments", "No appointment requests yet.");
            return;
        }
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Appointment a = list.get(i);
            labels[i] = a.queueNumber + " · " + a.status.label + "\n"
                    + a.serviceName + " — " + a.appointmentDate + " " + a.preferredTime;
        }
        new AlertDialog.Builder(this)
                .setTitle("My Appointments (tap to cancel)")
                .setItems(labels, (d, idx) -> {
                    Appointment a = list.get(idx);
                    if (!a.status.canCancel()) {
                        UiHelpers.toast(this, "Cannot cancel (" + a.status.label + ").");
                        return;
                    }
                    UiHelpers.promptText(this, "Cancel " + a.queueNumber, "Reason (optional)", "", r -> {
                        Result<Void> res = repo.cancelAppointment(a.id, r);
                        UiHelpers.toast(this, res.isOk() ? "Appointment cancelled." : res.error);
                    });
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void showNotifications() {
        long patientId = session.getPatientId();
        List<PatientNotification> list = patientId > 0 ? repo.getNotificationsForPatient(patientId) : new ArrayList<>();
        if (list.isEmpty()) {
            UiHelpers.alert(this, "Notifications", "No notifications yet.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (PatientNotification n : list) {
            sb.append(n.isRead ? "✓ " : "● ").append(n.title).append("\n")
                    .append(n.message).append("\n\n");
            if (!n.isRead) repo.markNotificationRead(n.id);
        }
        UiHelpers.alert(this, "Notifications (" + list.size() + ")", sb.toString());
    }
}
