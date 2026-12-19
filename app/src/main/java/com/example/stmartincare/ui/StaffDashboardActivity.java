package com.example.stmartincare.ui;

import android.app.AlertDialog;
import android.text.InputType;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.example.stmartincare.model.Appointment;
import com.example.stmartincare.model.DoctorSchedule;
import com.example.stmartincare.model.QueueEntry;
import com.example.stmartincare.model.Result;

import java.util.List;

/** Staff Dashboard UI: process incoming requests, update schedules & notify patients, manage queue & no-shows. */
public class StaffDashboardActivity extends BaseDashboardActivity {

    @Override
    protected void setupDashboard() {
        refreshHeader();
        clearActions();
        addAction("Process Incoming Requests (Pending)", this::showIncomingRequests);
        addAction("View Queue & Void No-Shows", this::promptQueueDate);
        addAction("Update Doctor Schedules & Notify Patients", this::showSchedulesToEdit);
    }

    @Override protected void onNavServices() { showSchedulesToEdit(); }
    @Override protected void onNavAppointments() { showIncomingRequests(); }
    @Override protected void onNavNotifications() { showIncomingRequests(); }
    @Override protected void onNavMore() { promptQueueDate(); }

    private void refreshHeader() {
        int pending = repo.getIncomingRequests().size();
        int todayQueue = repo.getQueueForDate(UiHelpers.todayIso()).size();
        setHeader("Staff Dashboard",
                "Pending requests: " + pending + " · Today's queue: " + todayQueue);
    }

    private void showIncomingRequests() {
        List<Appointment> list = repo.getIncomingRequests();
        if (list.isEmpty()) {
            UiHelpers.alert(this, "Incoming Requests", "No pending requests.");
            return;
        }
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Appointment a = list.get(i);
            labels[i] = "[" + a.priority.label + "] " + a.queueNumber + " · " + a.patientName
                    + "\n" + a.serviceName + " · " + a.doctorName
                    + "\n" + a.appointmentDate + " " + a.preferredTime;
        }
        new AlertDialog.Builder(this)
                .setTitle("Incoming Requests (" + list.size() + ")")
                .setItems(labels, (d, idx) -> showProcessDialog(list.get(idx)))
                .setNegativeButton("Close", null)
                .show();
    }

    private void showProcessDialog(Appointment a) {
        String[] actions = {"Accept", "Decline", "Reschedule"};
        new AlertDialog.Builder(this)
                .setTitle(a.queueNumber + " — " + a.patientName)
                .setItems(actions, (d, choice) -> {
                    if (choice == 0) {
                        Result<Void> r = repo.acceptAppointment(a.id, "Approved by staff");
                        UiHelpers.toast(this, r.isOk() ? "Accepted." : r.error);
                        refreshHeader();
                    } else if (choice == 1) {
                        UiHelpers.promptText(this, "Decline Reason", "Reason", "", reason -> {
                            Result<Void> r = repo.declineAppointment(a.id, reason);
                            UiHelpers.toast(this, r.isOk() ? "Declined." : r.error);
                            refreshHeader();
                        });
                    } else {
                        showRescheduleDialog(a);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showRescheduleDialog(Appointment a) {
        LinearLayout form = UiHelpers.makeForm(this);
        EditText etDate = UiHelpers.makeEditText(this, "New date (YYYY-MM-DD)", InputType.TYPE_CLASS_TEXT);
        etDate.setText(a.appointmentDate);
        EditText etTime = UiHelpers.makeEditText(this, "New time (HH:mm)", InputType.TYPE_CLASS_TEXT);
        etTime.setText(a.preferredTime);
        EditText etReason = UiHelpers.makeEditText(this, "Reason", InputType.TYPE_CLASS_TEXT);
        form.addView(etDate);
        form.addView(etTime);
        form.addView(etReason);

        new AlertDialog.Builder(this)
                .setTitle("Reschedule " + a.queueNumber)
                .setView(form)
                .setPositiveButton("Save", (d, w) -> {
                    Result<Void> r = repo.rescheduleAppointment(
                            a.id, etDate.getText().toString(), etTime.getText().toString(),
                            a.scheduleId, etReason.getText().toString());
                    UiHelpers.toast(this, r.isOk() ? "Rescheduled & patient notified." : r.error);
                    refreshHeader();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void promptQueueDate() {
        UiHelpers.promptText(this, "View Queue for Date", "YYYY-MM-DD", UiHelpers.todayIso(), this::showQueueForDate);
    }

    private void showQueueForDate(String date) {
        List<QueueEntry> queue = repo.getQueueForDate(date);
        if (queue.isEmpty()) {
            UiHelpers.alert(this, "Queue · " + date, "No active queued patients.");
            return;
        }
        String[] labels = new String[queue.size()];
        for (int i = 0; i < queue.size(); i++) {
            QueueEntry q = queue.get(i);
            labels[i] = "#" + q.position + " [" + q.priority.label + "] " + q.queueNumber
                    + " · " + q.patientName + "\n" + q.doctorName + " · " + q.status.label;
        }
        new AlertDialog.Builder(this)
                .setTitle("Queue · " + date + " (tap to void no-show)")
                .setItems(labels, (d, idx) -> {
                    QueueEntry entry = queue.get(idx);
                    Result<Void> r = repo.voidNoShow(entry.appointmentId, "No-show voided by staff");
                    UiHelpers.toast(this, r.isOk() ? "Voided as no-show." : r.error);
                    refreshHeader();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void showSchedulesToEdit() {
        List<DoctorSchedule> list = repo.getAllSchedules();
        if (list.isEmpty()) {
            UiHelpers.alert(this, "Schedules", "No doctor schedules found.");
            return;
        }
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            DoctorSchedule s = list.get(i);
            labels[i] = s.doctorName + " · " + s.dayLabel() + " " + s.startTime + "-" + s.endTime
                    + (s.active ? "" : " [Inactive]");
        }
        new AlertDialog.Builder(this)
                .setTitle("Select Schedule to Update")
                .setItems(labels, (d, idx) -> showEditScheduleDialog(list.get(idx)))
                .setNegativeButton("Close", null)
                .show();
    }

    private void showEditScheduleDialog(DoctorSchedule s) {
        LinearLayout form = UiHelpers.makeForm(this);
        EditText etDay = UiHelpers.makeEditText(this, "Day (1=Mon..7=Sun)", InputType.TYPE_CLASS_NUMBER);
        etDay.setText(String.valueOf(s.dayOfWeek));
        EditText etStart = UiHelpers.makeEditText(this, "Start (HH:mm)", InputType.TYPE_CLASS_TEXT);
        etStart.setText(s.startTime);
        EditText etEnd = UiHelpers.makeEditText(this, "End (HH:mm)", InputType.TYPE_CLASS_TEXT);
        etEnd.setText(s.endTime);
        EditText etRoom = UiHelpers.makeEditText(this, "Room", InputType.TYPE_CLASS_TEXT);
        if (s.room != null) etRoom.setText(s.room);
        EditText etReason = UiHelpers.makeEditText(this, "Change reason (sent to patients)", InputType.TYPE_CLASS_TEXT);
        CheckBox cbByAppt = new CheckBox(this);
        cbByAppt.setText("By appointment");
        cbByAppt.setChecked(s.byAppointment);
        CheckBox cbActive = new CheckBox(this);
        cbActive.setText("Active");
        cbActive.setChecked(s.active);

        form.addView(etDay);
        form.addView(etStart);
        form.addView(etEnd);
        form.addView(etRoom);
        form.addView(etReason);
        form.addView(cbByAppt);
        form.addView(cbActive);

        new AlertDialog.Builder(this)
                .setTitle("Update " + s.doctorName)
                .setView(UiHelpers.scrollWrap(this, form))
                .setPositiveButton("Update & Notify", (d, w) -> {
                    int day;
                    try {
                        day = Integer.parseInt(etDay.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        UiHelpers.toast(this, "Day must be 1 to 7.");
                        return;
                    }
                    Result<Integer> r = repo.updateScheduleAndNotify(
                            s.id, day, etStart.getText().toString(), etEnd.getText().toString(),
                            cbByAppt.isChecked(), etRoom.getText().toString(),
                            cbActive.isChecked(), etReason.getText().toString());
                    if (!r.isOk()) {
                        UiHelpers.toast(this, r.error);
                    } else {
                        UiHelpers.alert(this, "Schedule Updated",
                                "Affected patients notified: " + r.value);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
