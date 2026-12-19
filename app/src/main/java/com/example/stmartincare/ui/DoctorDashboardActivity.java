package com.example.stmartincare.ui;

import com.example.stmartincare.model.Doctor;
import com.example.stmartincare.model.QueueEntry;
import com.example.stmartincare.model.Result;

import java.util.List;

/** Doctor Dashboard UI: view today's patient list and configure daily patient capacity. */
public class DoctorDashboardActivity extends BaseDashboardActivity {

    private long doctorId;

    @Override
    protected void setupDashboard() {
        doctorId = session.getDoctorId();
        refreshHeader();
        clearActions();
        addAction("View Today's Patient List", () -> showPatientsForDate(UiHelpers.todayIso()));
        addAction("View Patient List by Date", () ->
                UiHelpers.promptText(this, "Date (YYYY-MM-DD)", "YYYY-MM-DD", UiHelpers.todayIso(),
                        this::showPatientsForDate));
        addAction("Set Daily Patient Capacity", this::showCapacityDialog);
    }

    @Override protected void onNavServices() { showCapacityDialog(); }
    @Override protected void onNavAppointments() { showPatientsForDate(UiHelpers.todayIso()); }
    @Override protected void onNavNotifications() {
        UiHelpers.promptText(this, "Date (YYYY-MM-DD)", "YYYY-MM-DD", UiHelpers.todayIso(), this::showPatientsForDate);
    }
    @Override protected void onNavMore() { showCapacityDialog(); }

    private void refreshHeader() {
        Doctor doc = doctorId > 0 ? repo.getDoctorById(doctorId) : null;
        if (doc == null) {
            setHeader("Doctor Dashboard", "No linked doctor profile.");
            return;
        }
        int remaining = repo.getRemainingCapacityForDoctor(doctorId, UiHelpers.todayIso());
        setHeader(doc.fullName, doc.specialty
                + "\nDaily limit: " + doc.dailyPatientLimit
                + " · Remaining today: " + remaining);
    }

    private void showPatientsForDate(String date) {
        if (doctorId <= 0) {
            UiHelpers.toast(this, "No doctor profile linked.");
            return;
        }
        List<QueueEntry> list = repo.getTodaysPatientsForDoctor(doctorId, date);
        if (list.isEmpty()) {
            UiHelpers.alert(this, "Patients · " + date, "No patients scheduled for this date.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (QueueEntry q : list) {
            sb.append("#").append(q.position).append(" [").append(q.priority.label).append("] ")
                    .append(q.queueNumber).append("\n")
                    .append("  ").append(q.patientName).append(" (").append(q.patientPhone).append(")\n")
                    .append("  ").append(q.serviceName).append(" · ").append(q.preferredTime)
                    .append(" · ").append(q.status.label).append("\n\n");
        }
        UiHelpers.alert(this, "Patients · " + date + " (" + list.size() + ")", sb.toString());
    }

    private void showCapacityDialog() {
        Doctor doc = doctorId > 0 ? repo.getDoctorById(doctorId) : null;
        String current = doc != null ? String.valueOf(doc.dailyPatientLimit) : "20";
        UiHelpers.promptText(this, "Daily Patient Limit", "1 - 100", current, value -> {
            int limit;
            try {
                limit = Integer.parseInt(value.trim());
            } catch (NumberFormatException e) {
                UiHelpers.toast(this, "Enter a valid number.");
                return;
            }
            Result<Void> r = repo.updateDoctorDailyLimit(doctorId, limit);
            UiHelpers.toast(this, r.isOk() ? "Daily limit updated to " + limit + "." : r.error);
            refreshHeader();
        });
    }
}
