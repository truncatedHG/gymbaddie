package com.example.stmartincare.ui;

import android.app.AlertDialog;
import android.text.InputType;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;

import com.example.stmartincare.model.Appointment;
import com.example.stmartincare.model.AppointmentReport;
import com.example.stmartincare.model.Doctor;
import com.example.stmartincare.model.DoctorSchedule;
import com.example.stmartincare.model.OutpatientService;
import com.example.stmartincare.model.Patient;
import com.example.stmartincare.model.QueueEntry;
import com.example.stmartincare.model.QueuePriority;
import com.example.stmartincare.model.Result;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Admin Dashboard UI: full CRUD, request processing, queue priority, ER transfer, reports. */
public class AdminDashboardActivity extends BaseDashboardActivity {

    @Override
    protected void setupDashboard() {
        refreshHeader();
        clearActions();
        addAction("Reports (Appointments & Queue)", this::showReportsDialog);
        addAction("Accept / Decline / Reschedule Requests", this::showIncomingRequests);
        addAction("Queue Priority (PWD / Senior) & ER Transfer", this::promptQueueDate);
        addAction("Manage Patients (Add / Edit / Remove)", this::showPatients);
        addAction("Manage Doctors (Add / Edit / Remove)", this::showDoctors);
        addAction("Manage Services (Add / Edit / Remove)", this::showServices);
        addAction("Manage Schedules (Add / Update & Notify / Remove)", this::showSchedules);
        addAction("Manage Appointments (View / Remove)", this::showAppointments);
    }

    @Override protected void onNavServices() { showServices(); }
    @Override protected void onNavAppointments() { showAppointments(); }
    @Override protected void onNavNotifications() { showIncomingRequests(); }
    @Override protected void onNavMore() { promptQueueDate(); }

    private void refreshHeader() {
        setHeader("Admin Dashboard",
                "Patients: " + repo.getAllPatients().size()
                        + " · Doctors: " + repo.getAllDoctors().size()
                        + " · Services: " + repo.getAllServices().size()
                        + "\nPending requests: " + repo.getIncomingRequests().size());
    }

    private void showReportsDialog() {
        String today = UiHelpers.todayIso();
        String start = today.substring(0, 8) + "01";
        String end = today.substring(0, 8) + "31";
        AppointmentReport r = repo.getAppointmentReport(start, end);
        StringBuilder sb = new StringBuilder();
        sb.append("Period: ").append(start).append(" to ").append(end).append("\n\n")
                .append("Total Appointments: ").append(r.totalAppointments).append("\n")
                .append("Pending: ").append(r.pendingCount).append("\n")
                .append("Accepted: ").append(r.acceptedCount).append("\n")
                .append("Declined: ").append(r.declinedCount).append("\n")
                .append("Rescheduled: ").append(r.rescheduledCount).append("\n")
                .append("Cancelled: ").append(r.cancelledCount).append("\n")
                .append("No-show (Voided): ").append(r.noShowVoidedCount).append("\n")
                .append("ER Transferred: ").append(r.erTransferredCount).append("\n\n")
                .append("Priority Breakdown\n")
                .append("• Regular: ").append(r.regularCount).append("\n")
                .append("• Senior Citizen: ").append(r.seniorCitizenCount).append("\n")
                .append("• PWD: ").append(r.pwdCount).append("\n")
                .append("• Emergency: ").append(r.emergencyCount).append("\n\n")
                .append("Active Queue: ").append(r.activeQueueCount)
                .append(" (Est. wait: ").append(r.estimatedQueueWaitMinutes).append(" mins)\n\n");
        if (!r.countByService.isEmpty()) {
            sb.append("By Service\n");
            for (Map.Entry<String, Integer> e : r.countByService.entrySet()) {
                sb.append("• ").append(e.getKey()).append(": ").append(e.getValue()).append("\n");
            }
        }
        UiHelpers.alert(this, "Appointments & Queue Report", sb.toString());
    }

    private void showIncomingRequests() {
        List<Appointment> list = repo.getIncomingRequests();
        if (list.isEmpty()) {
            UiHelpers.alert(this, "Requests", "No pending appointment requests.");
            return;
        }
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Appointment a = list.get(i);
            labels[i] = "[" + a.priority.label + "] " + a.queueNumber + " · " + a.patientName
                    + "\n" + a.serviceName + " — " + a.appointmentDate + " " + a.preferredTime;
        }
        new AlertDialog.Builder(this)
                .setTitle("Process Requests")
                .setItems(labels, (d, idx) -> {
                    Appointment a = list.get(idx);
                    new AlertDialog.Builder(this)
                            .setTitle(a.queueNumber)
                            .setItems(new String[]{"Accept", "Decline", "Reschedule", "Transfer to ER"}, (dd, c) -> {
                                if (c == 0) {
                                    UiHelpers.toast(this, repo.acceptAppointment(a.id, "Accepted by admin").isOk() ? "Accepted." : "Failed.");
                                } else if (c == 1) {
                                    UiHelpers.promptText(this, "Decline Reason", "Reason", "", r -> {
                                        repo.declineAppointment(a.id, r);
                                        UiHelpers.toast(this, "Declined.");
                                        refreshHeader();
                                    });
                                } else if (c == 2) {
                                    promptReschedule(a);
                                } else {
                                    repo.transferToEmergencyRoom(a.id, "Transferred to ER by admin");
                                    UiHelpers.toast(this, "Transferred to ER.");
                                }
                                refreshHeader();
                            })
                            .show();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void promptReschedule(Appointment a) {
        LinearLayout form = UiHelpers.makeForm(this);
        EditText etDate = UiHelpers.makeEditText(this, "YYYY-MM-DD", InputType.TYPE_CLASS_TEXT);
        etDate.setText(a.appointmentDate);
        EditText etTime = UiHelpers.makeEditText(this, "HH:mm", InputType.TYPE_CLASS_TEXT);
        etTime.setText(a.preferredTime);
        EditText etReason = UiHelpers.makeEditText(this, "Reason", InputType.TYPE_CLASS_TEXT);
        form.addView(etDate);
        form.addView(etTime);
        form.addView(etReason);
        new AlertDialog.Builder(this)
                .setTitle("Reschedule " + a.queueNumber)
                .setView(form)
                .setPositiveButton("Save", (d, w) -> {
                    Result<Void> r = repo.rescheduleAppointment(a.id,
                            etDate.getText().toString(), etTime.getText().toString(),
                            a.scheduleId, etReason.getText().toString());
                    UiHelpers.toast(this, r.isOk() ? "Rescheduled." : r.error);
                    refreshHeader();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void promptQueueDate() {
        UiHelpers.promptText(this, "Queue Date", "YYYY-MM-DD", UiHelpers.todayIso(), this::showQueueActions);
    }

    private void showQueueActions(String date) {
        List<QueueEntry> queue = repo.getQueueForDate(date);
        if (queue.isEmpty()) {
            UiHelpers.alert(this, "Queue · " + date, "No active queued patients.");
            return;
        }
        String[] labels = new String[queue.size()];
        for (int i = 0; i < queue.size(); i++) {
            QueueEntry q = queue.get(i);
            labels[i] = "#" + q.position + " [" + q.priority.label + "] " + q.queueNumber
                    + " · " + q.patientName;
        }
        new AlertDialog.Builder(this)
                .setTitle("Queue · " + date)
                .setItems(labels, (d, idx) -> {
                    QueueEntry q = queue.get(idx);
                    String[] opts = {"Set PWD Priority", "Set Senior Citizen Priority", "Set Regular Priority", "Transfer to ER", "Void No-Show"};
                    new AlertDialog.Builder(this)
                            .setTitle(q.queueNumber + " — " + q.patientName)
                            .setItems(opts, (dd, c) -> {
                                Result<Void> r;
                                if (c == 0) r = repo.setQueuePriority(q.appointmentId, QueuePriority.PWD, "PWD priority");
                                else if (c == 1) r = repo.setQueuePriority(q.appointmentId, QueuePriority.SENIOR_CITIZEN, "Senior citizen priority");
                                else if (c == 2) r = repo.setQueuePriority(q.appointmentId, QueuePriority.REGULAR, "Regular queue");
                                else if (c == 3) r = repo.transferToEmergencyRoom(q.appointmentId, "Emergency transfer by admin");
                                else r = repo.voidNoShow(q.appointmentId, "Voided by admin");
                                UiHelpers.toast(this, r.isOk() ? "Updated." : r.error);
                                refreshHeader();
                            })
                            .show();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    // ---- CRUD: Patients ----

    private void showPatients() {
        List<Patient> list = repo.getAllPatients();
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Patient p = list.get(i);
            labels[i] = p.fullName + " (" + p.phone + ")"
                    + (p.isPwd ? " [PWD]" : "")
                    + (p.isSeniorCitizen ? " [Senior]" : "");
        }
        new AlertDialog.Builder(this)
                .setTitle("Patients (" + list.size() + ")")
                .setItems(labels, (d, idx) -> editOrDeletePatient(list.get(idx)))
                .setPositiveButton("Add Patient", (d, w) -> editOrDeletePatient(null))
                .setNegativeButton("Close", null)
                .show();
    }

    private void editOrDeletePatient(Patient p) {
        LinearLayout form = UiHelpers.makeForm(this);
        EditText etName = UiHelpers.makeEditText(this, "Full name", InputType.TYPE_CLASS_TEXT);
        EditText etPhone = UiHelpers.makeEditText(this, "Phone", InputType.TYPE_CLASS_PHONE);
        EditText etEmail = UiHelpers.makeEditText(this, "Email (optional)", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText etAddr = UiHelpers.makeEditText(this, "Address (optional)", InputType.TYPE_CLASS_TEXT);
        CheckBox cbPwd = new CheckBox(this);
        cbPwd.setText("PWD");
        CheckBox cbSenior = new CheckBox(this);
        cbSenior.setText("Senior Citizen");
        if (p != null) {
            etName.setText(p.fullName);
            etPhone.setText(p.phone);
            if (p.email != null) etEmail.setText(p.email);
            if (p.address != null) etAddr.setText(p.address);
            cbPwd.setChecked(p.isPwd);
            cbSenior.setChecked(p.isSeniorCitizen);
        }
        form.addView(etName);
        form.addView(etPhone);
        form.addView(etEmail);
        form.addView(etAddr);
        form.addView(cbPwd);
        form.addView(cbSenior);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(p == null ? "Add Patient" : "Edit Patient")
                .setView(UiHelpers.scrollWrap(this, form))
                .setPositiveButton("Save", (d, w) -> {
                    boolean ok;
                    String err;
                    if (p == null) {
                        Result<Long> r = repo.addPatient(etName.getText().toString(), etPhone.getText().toString(),
                                etEmail.getText().toString(), etAddr.getText().toString(), null,
                                cbPwd.isChecked(), cbSenior.isChecked());
                        ok = r.isOk();
                        err = r.error;
                    } else {
                        Result<Void> r = repo.updatePatient(p.id, etName.getText().toString(), etPhone.getText().toString(),
                                etEmail.getText().toString(), etAddr.getText().toString(), p.dateOfBirth,
                                cbPwd.isChecked(), cbSenior.isChecked(), p.active);
                        ok = r.isOk();
                        err = r.error;
                    }
                    UiHelpers.toast(this, ok ? "Saved." : err);
                    refreshHeader();
                })
                .setNegativeButton("Cancel", null);
        if (p != null) {
            b.setNeutralButton("Remove", (d, w) -> {
                Result<Void> r = repo.removePatient(p.id);
                UiHelpers.toast(this, r.isOk() ? "Removed." : r.error);
                refreshHeader();
            });
        }
        b.show();
    }

    // ---- CRUD: Doctors ----

    private void showDoctors() {
        List<Doctor> list = repo.getAllDoctors();
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Doctor doc = list.get(i);
            labels[i] = doc.fullName + " — " + doc.specialty + " (limit: " + doc.dailyPatientLimit + ")";
        }
        new AlertDialog.Builder(this)
                .setTitle("Doctors (" + list.size() + ")")
                .setItems(labels, (d, idx) -> editOrDeleteDoctor(list.get(idx)))
                .setPositiveButton("Add Doctor", (d, w) -> editOrDeleteDoctor(null))
                .setNegativeButton("Close", null)
                .show();
    }

    private void editOrDeleteDoctor(Doctor doc) {
        LinearLayout form = UiHelpers.makeForm(this);
        EditText etName = UiHelpers.makeEditText(this, "Full name", InputType.TYPE_CLASS_TEXT);
        EditText etSpec = UiHelpers.makeEditText(this, "Specialty", InputType.TYPE_CLASS_TEXT);
        EditText etLic = UiHelpers.makeEditText(this, "License # (optional)", InputType.TYPE_CLASS_TEXT);
        EditText etPhone = UiHelpers.makeEditText(this, "Phone (optional)", InputType.TYPE_CLASS_PHONE);
        EditText etLimit = UiHelpers.makeEditText(this, "Daily limit", InputType.TYPE_CLASS_NUMBER);
        etLimit.setText("20");
        if (doc != null) {
            etName.setText(doc.fullName);
            etSpec.setText(doc.specialty);
            if (doc.licenseNumber != null) etLic.setText(doc.licenseNumber);
            if (doc.phone != null) etPhone.setText(doc.phone);
            etLimit.setText(String.valueOf(doc.dailyPatientLimit));
        }
        form.addView(etName);
        form.addView(etSpec);
        form.addView(etLic);
        form.addView(etPhone);
        form.addView(etLimit);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(doc == null ? "Add Doctor" : "Edit Doctor")
                .setView(UiHelpers.scrollWrap(this, form))
                .setPositiveButton("Save", (d, w) -> {
                    int limit;
                    try {
                        limit = Integer.parseInt(etLimit.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        UiHelpers.toast(this, "Daily limit must be a number.");
                        return;
                    }
                    boolean ok;
                    String err;
                    if (doc == null) {
                        Result<Long> r = repo.addDoctor(etName.getText().toString(), etSpec.getText().toString(),
                                etLic.getText().toString(), etPhone.getText().toString(), limit);
                        ok = r.isOk();
                        err = r.error;
                    } else {
                        Result<Void> r = repo.updateDoctor(doc.id, etName.getText().toString(), etSpec.getText().toString(),
                                etLic.getText().toString(), etPhone.getText().toString(), limit, doc.active);
                        ok = r.isOk();
                        err = r.error;
                    }
                    UiHelpers.toast(this, ok ? "Saved." : err);
                    refreshHeader();
                })
                .setNegativeButton("Cancel", null);
        if (doc != null) {
            b.setNeutralButton("Remove", (d, w) -> {
                Result<Void> r = repo.removeDoctor(doc.id);
                UiHelpers.toast(this, r.isOk() ? "Removed." : r.error);
                refreshHeader();
            });
        }
        b.show();
    }

    // ---- CRUD: Services ----

    private void showServices() {
        List<OutpatientService> list = repo.getAllServices();
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            OutpatientService s = list.get(i);
            labels[i] = s.name + " (" + s.department + ", " + s.avgDurationMinutes + "m)";
        }
        new AlertDialog.Builder(this)
                .setTitle("Services (" + list.size() + ")")
                .setItems(labels, (d, idx) -> editOrDeleteService(list.get(idx)))
                .setPositiveButton("Add Service", (d, w) -> editOrDeleteService(null))
                .setNegativeButton("Close", null)
                .show();
    }

    private void editOrDeleteService(OutpatientService s) {
        LinearLayout form = UiHelpers.makeForm(this);
        EditText etName = UiHelpers.makeEditText(this, "Service name", InputType.TYPE_CLASS_TEXT);
        EditText etDept = UiHelpers.makeEditText(this, "Department", InputType.TYPE_CLASS_TEXT);
        EditText etDesc = UiHelpers.makeEditText(this, "Description", InputType.TYPE_CLASS_TEXT);
        EditText etDur = UiHelpers.makeEditText(this, "Avg duration (minutes)", InputType.TYPE_CLASS_NUMBER);
        etDur.setText("15");
        if (s != null) {
            etName.setText(s.name);
            etDept.setText(s.department);
            if (s.description != null) etDesc.setText(s.description);
            etDur.setText(String.valueOf(s.avgDurationMinutes));
        }
        form.addView(etName);
        form.addView(etDept);
        form.addView(etDesc);
        form.addView(etDur);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(s == null ? "Add Service" : "Edit Service")
                .setView(UiHelpers.scrollWrap(this, form))
                .setPositiveButton("Save", (d, w) -> {
                    int dur;
                    try {
                        dur = Integer.parseInt(etDur.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        UiHelpers.toast(this, "Duration must be a number.");
                        return;
                    }
                    boolean ok;
                    String err;
                    if (s == null) {
                        Result<Long> r = repo.addService(etName.getText().toString(), etDept.getText().toString(),
                                etDesc.getText().toString(), dur);
                        ok = r.isOk();
                        err = r.error;
                    } else {
                        Result<Void> r = repo.updateService(s.id, etName.getText().toString(), etDept.getText().toString(),
                                etDesc.getText().toString(), dur, s.active);
                        ok = r.isOk();
                        err = r.error;
                    }
                    UiHelpers.toast(this, ok ? "Saved." : err);
                    refreshHeader();
                })
                .setNegativeButton("Cancel", null);
        if (s != null) {
            b.setNeutralButton("Remove", (d, w) -> {
                Result<Void> r = repo.removeService(s.id);
                UiHelpers.toast(this, r.isOk() ? "Removed." : r.error);
                refreshHeader();
            });
        }
        b.show();
    }

    // ---- CRUD: Schedules ----

    private void showSchedules() {
        List<DoctorSchedule> list = repo.getAllSchedules();
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            DoctorSchedule s = list.get(i);
            labels[i] = s.doctorName + " · " + s.dayLabel() + " " + s.startTime + "-" + s.endTime;
        }
        new AlertDialog.Builder(this)
                .setTitle("Schedules (" + list.size() + ")")
                .setItems(labels, (d, idx) -> showDeleteOrNotifySchedule(list.get(idx)))
                .setPositiveButton("Add Schedule", (d, w) -> showAddScheduleDialog())
                .setNegativeButton("Close", null)
                .show();
    }

    private void showAddScheduleDialog() {
        List<Doctor> doctors = repo.getAllDoctors();
        List<OutpatientService> services = repo.getAllServices();
        if (doctors.isEmpty() || services.isEmpty()) {
            UiHelpers.toast(this, "Add a doctor and service first.");
            return;
        }
        LinearLayout form = UiHelpers.makeForm(this);
        List<String> docNames = new ArrayList<>();
        for (Doctor d : doctors) docNames.add(d.fullName);
        Spinner spDoc = UiHelpers.makeSpinner(this, docNames);

        List<String> svcNames = new ArrayList<>();
        for (OutpatientService s : services) svcNames.add(s.name);
        Spinner spSvc = UiHelpers.makeSpinner(this, svcNames);

        EditText etDay = UiHelpers.makeEditText(this, "Day (1=Mon..7=Sun)", InputType.TYPE_CLASS_NUMBER);
        etDay.setText("1");
        EditText etStart = UiHelpers.makeEditText(this, "Start (HH:mm)", InputType.TYPE_CLASS_TEXT);
        etStart.setText("08:00");
        EditText etEnd = UiHelpers.makeEditText(this, "End (HH:mm)", InputType.TYPE_CLASS_TEXT);
        etEnd.setText("12:00");
        EditText etRoom = UiHelpers.makeEditText(this, "Room", InputType.TYPE_CLASS_TEXT);
        CheckBox cbByAppt = new CheckBox(this);
        cbByAppt.setText("By appointment");

        form.addView(UiHelpers.makeLabel(this, "Doctor"));
        form.addView(spDoc);
        form.addView(UiHelpers.makeLabel(this, "Service"));
        form.addView(spSvc);
        form.addView(etDay);
        form.addView(etStart);
        form.addView(etEnd);
        form.addView(etRoom);
        form.addView(cbByAppt);

        new AlertDialog.Builder(this)
                .setTitle("Add Schedule")
                .setView(UiHelpers.scrollWrap(this, form))
                .setPositiveButton("Add", (d, w) -> {
                    int day;
                    try {
                        day = Integer.parseInt(etDay.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        UiHelpers.toast(this, "Day must be 1 to 7.");
                        return;
                    }
                    Result<Long> r = repo.addSchedule(
                            doctors.get(spDoc.getSelectedItemPosition()).id,
                            services.get(spSvc.getSelectedItemPosition()).id,
                            day, etStart.getText().toString(), etEnd.getText().toString(),
                            cbByAppt.isChecked(), etRoom.getText().toString(), null);
                    UiHelpers.toast(this, r.isOk() ? "Schedule added." : r.error);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDeleteOrNotifySchedule(DoctorSchedule s) {
        new AlertDialog.Builder(this)
                .setTitle(s.doctorName + " · " + s.dayLabel())
                .setItems(new String[]{"Update Hours & Notify Patients", "Remove Schedule"}, (d, c) -> {
                    if (c == 0) {
                        UiHelpers.promptText(this, "Reason for Change", "e.g. Emergency rounds", "", reason -> {
                            Result<Integer> r = repo.updateScheduleAndNotify(
                                    s.id, s.dayOfWeek, s.startTime, s.endTime,
                                    s.byAppointment, s.room, s.active, reason);
                            UiHelpers.toast(this, r.isOk() ? "Notified " + r.value + " patients." : r.error);
                        });
                    } else {
                        Result<Void> r = repo.removeSchedule(s.id);
                        UiHelpers.toast(this, r.isOk() ? "Schedule removed." : r.error);
                    }
                })
                .show();
    }

    // ---- CRUD: Appointments ----

    private void showAppointments() {
        List<Appointment> list = repo.getAllAppointments();
        if (list.isEmpty()) {
            UiHelpers.alert(this, "Appointments", "No appointments recorded.");
            return;
        }
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Appointment a = list.get(i);
            labels[i] = a.queueNumber + " [" + a.status.label + "] · " + a.patientName
                    + "\n" + a.appointmentDate + " " + a.preferredTime;
        }
        new AlertDialog.Builder(this)
                .setTitle("All Appointments (tap to remove)")
                .setItems(labels, (d, idx) -> {
                    Appointment a = list.get(idx);
                    Result<Void> r = repo.removeAppointment(a.id);
                    UiHelpers.toast(this, r.isOk() ? "Appointment removed." : r.error);
                    refreshHeader();
                })
                .setNegativeButton("Close", null)
                .show();
    }
}
