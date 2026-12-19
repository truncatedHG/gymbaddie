package com.example.stmartincare.data;

import static com.example.stmartincare.data.DBHelper.T_APPOINTMENTS;
import static com.example.stmartincare.data.DBHelper.T_DOCTORS;
import static com.example.stmartincare.data.DBHelper.T_NOTIFICATIONS;
import static com.example.stmartincare.data.DBHelper.T_PATIENTS;
import static com.example.stmartincare.data.DBHelper.T_SCHEDULES;
import static com.example.stmartincare.data.DBHelper.T_SERVICES;
import static com.example.stmartincare.data.DBHelper.T_USERS;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;

import com.example.stmartincare.model.Appointment;
import com.example.stmartincare.model.AppointmentReport;
import com.example.stmartincare.model.AppointmentStatus;
import com.example.stmartincare.model.Doctor;
import com.example.stmartincare.model.DoctorSchedule;
import com.example.stmartincare.model.HospitalRules;
import com.example.stmartincare.model.OutpatientService;
import com.example.stmartincare.model.Patient;
import com.example.stmartincare.model.PatientNotification;
import com.example.stmartincare.model.QueueEntry;
import com.example.stmartincare.model.QueuePriority;
import com.example.stmartincare.model.Result;
import com.example.stmartincare.model.Role;
import com.example.stmartincare.model.User;
import com.example.stmartincare.service.BookingAssistant;
import com.example.stmartincare.service.ScheduleValidator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Centralized backend repository for St. Martin Maternity & Pediatric Hospital (St. Martin Care).
 * Covers all four system modules:
 * - Patients: browse services/schedules, submit appointment requests, get queue numbers,
 *   track statuses, cancel requests, view booking guide / emergency ER screening
 * - Staff: view/process incoming requests, update doctor schedules and notify affected patients,
 *   view queue and void no-shows
 * - Doctors: view today's patient list, configure daily patient capacity
 * - Admin: full CRUD for patients, doctors, services, schedules, and appointments;
 *   accept/decline/reschedule requests; manage schedule changes & notifications;
 *   set PWD/Senior Citizen queue priority; transfer emergencies to ER; view reports
 */
public class HospitalRepository {

    private static volatile HospitalRepository instance;

    private final DBHelper helper;

    public static HospitalRepository get(Context context) {
        if (instance == null) {
            synchronized (HospitalRepository.class) {
                if (instance == null) {
                    instance = new HospitalRepository(new DBHelper(context.getApplicationContext()));
                }
            }
        }
        return instance;
    }

    /** Visible for tests (e.g. with an in-memory {@link DBHelper}). */
    public HospitalRepository(DBHelper helper) {
        this.helper = helper;
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    // ------------------------------------------------------------------------------------
    // Authentication & User Accounts
    // ------------------------------------------------------------------------------------

    public static final class LoginResult {
        public final Role role;
        /** 0 for built-in admin. */
        public final long userId;
        public final Long doctorId;
        public final Long patientId;

        public LoginResult(Role role, long userId, Long doctorId, Long patientId) {
            this.role = role;
            this.userId = userId;
            this.doctorId = doctorId;
            this.patientId = patientId;
        }
    }

    public Result<LoginResult> login(String username, String password) {
        if (Validator.isBlank(username) || password == null || password.isEmpty()) {
            return Result.fail("Enter your username and password.");
        }
        String name = username.trim();
        if (HospitalRules.ADMIN_USERNAME.equals(name) && HospitalRules.ADMIN_PASSWORD.equals(password)) {
            return Result.ok(new LoginResult(Role.ADMIN, 0, null, null));
        }
        try (Cursor c = db().rawQuery(
                "SELECT id, role, password_hash, password_salt, linked_doctor_id, linked_patient_id, active "
                        + "FROM " + T_USERS + " WHERE username = ?",
                new String[]{name})) {
            if (!c.moveToFirst() || !PasswordHasher.matches(password, c.getString(3), c.getString(2))) {
                return Result.fail("Invalid username or password.");
            }
            if (c.getInt(6) == 0) {
                return Result.fail("This account has been deactivated.");
            }
            Long doctorId = c.isNull(4) ? null : c.getLong(4);
            Long patientId = c.isNull(5) ? null : c.getLong(5);
            return Result.ok(new LoginResult(Role.valueOf(c.getString(1)), c.getLong(0), doctorId, patientId));
        }
    }

    public boolean isUsernameTaken(String username) {
        if (Validator.isBlank(username)) return false;
        String name = username.trim();
        if (HospitalRules.ADMIN_USERNAME.equalsIgnoreCase(name)) return true;
        return DatabaseUtils.longForQuery(db(),
                "SELECT COUNT(*) FROM " + T_USERS + " WHERE username = ?", new String[]{name}) > 0;
    }

    /** Patient self-registration creating both a patient record and a login account. */
    public Result<Long> registerPatient(String fullName, String username, String password,
                                        String phone, String email, String address,
                                        String dateOfBirth, boolean isPwd, boolean isSeniorCitizen) {
        String error = firstError(
                Validator.fullName(fullName),
                Validator.username(username),
                Validator.password(password),
                Validator.phone(phone),
                Validator.emailOptional(email));
        if (error != null) return Result.fail(error);
        if (isUsernameTaken(username)) return Result.fail("Username is already taken.");

        SQLiteDatabase db = db();
        long now = System.currentTimeMillis();
        String salt = PasswordHasher.newSalt();
        db.beginTransaction();
        try {
            ContentValues pcv = new ContentValues();
            pcv.put("full_name", fullName.trim());
            pcv.put("phone", Validator.normalizePhone(phone));
            pcv.put("email", emptyToNull(email));
            pcv.put("address", emptyToNull(address));
            pcv.put("date_of_birth", emptyToNull(dateOfBirth));
            pcv.put("is_pwd", isPwd ? 1 : 0);
            pcv.put("is_senior_citizen", isSeniorCitizen ? 1 : 0);
            pcv.put("active", 1);
            pcv.put("created_at", now);
            long patientId = db.insertOrThrow(T_PATIENTS, null, pcv);

            ContentValues ucv = new ContentValues();
            ucv.put("role", Role.PATIENT.name());
            ucv.put("full_name", fullName.trim());
            ucv.put("username", username.trim());
            ucv.put("password_hash", PasswordHasher.hash(password, salt));
            ucv.put("password_salt", salt);
            ucv.put("phone", Validator.normalizePhone(phone));
            ucv.put("email", emptyToNull(email));
            ucv.put("linked_patient_id", patientId);
            ucv.put("active", 1);
            ucv.put("created_at", now);
            long userId = db.insertOrThrow(T_USERS, null, ucv);

            ContentValues link = new ContentValues();
            link.put("user_id", userId);
            db.update(T_PATIENTS, link, "id = ?", new String[]{String.valueOf(patientId)});

            db.setTransactionSuccessful();
            return Result.ok(patientId);
        } catch (SQLiteConstraintException e) {
            return Result.fail("Username is already taken.");
        } finally {
            db.endTransaction();
        }
    }

    public User getUserById(long userId) {
        try (Cursor c = db().rawQuery(
                "SELECT id, role, full_name, username, phone, email, linked_doctor_id, "
                        + "linked_patient_id, active, created_at FROM " + T_USERS + " WHERE id = ?",
                new String[]{String.valueOf(userId)})) {
            if (!c.moveToFirst()) return null;
            return new User(
                    c.getLong(0),
                    Role.valueOf(c.getString(1)),
                    c.getString(2),
                    c.getString(3),
                    c.getString(4),
                    c.getString(5),
                    c.isNull(6) ? null : c.getLong(6),
                    c.isNull(7) ? null : c.getLong(7),
                    c.getInt(8) == 1,
                    c.getLong(9));
        }
    }

    // ------------------------------------------------------------------------------------
    // Patients Module
    // ------------------------------------------------------------------------------------

    public static final class SubmissionResult {
        public final Appointment appointment;
        public final BookingAssistant.AssistantResponse assistantResponse;

        public SubmissionResult(Appointment appointment,
                                BookingAssistant.AssistantResponse assistantResponse) {
            this.appointment = appointment;
            this.assistantResponse = assistantResponse;
        }
    }

    /**
     * Submits a patient appointment request with validation, emergency screening,
     * schedule/capacity check, and automatic queue number assignment.
     *
     * If the rule-based assistant detects emergency keywords, the request is flagged
     * with ER guidance and NOT added as a normal waiting OPD appointment.
     */
    public Result<SubmissionResult> submitAppointmentRequest(
            Long existingPatientId,
            String patientName,
            String patientPhone,
            String patientEmail,
            long serviceId,
            long doctorId,
            Long scheduleId,
            String appointmentDate,
            String preferredTime,
            String reason,
            boolean isPwd,
            boolean isSeniorCitizen) {

        String error = firstError(
                Validator.fullName(patientName),
                Validator.phone(patientPhone),
                Validator.emailOptional(patientEmail),
                Validator.appointmentDate(appointmentDate),
                Validator.time24h(preferredTime));
        if (error != null) return Result.fail(error);

        // Rule-based emergency screening
        BookingAssistant.AssistantResponse screening = BookingAssistant.screenInput(reason);
        if (screening.isEmergency) {
            return Result.ok(new SubmissionResult(null, screening));
        }

        if (!ScheduleValidator.isTimeWithinSlot(preferredTime,
                HospitalRules.OPD_OPEN_TIME, HospitalRules.OPD_CLOSE_TIME)) {
            return Result.fail("Outpatient appointments must be within OPD hours (06:00 - 17:00).");
        }

        Doctor doctor = getDoctorById(doctorId);
        if (doctor == null || !doctor.active) {
            return Result.fail("Selected doctor is not available.");
        }
        OutpatientService service = getServiceById(serviceId);
        if (service == null || !service.active) {
            return Result.fail("Selected outpatient service is not available.");
        }

        int dayOfWeek = ScheduleValidator.dayOfWeekFromDate(appointmentDate);
        if (dayOfWeek < 0) return Result.fail("Invalid appointment date.");

        if (scheduleId != null) {
            DoctorSchedule schedule = getScheduleById(scheduleId);
            if (schedule == null || !schedule.active || schedule.doctorId != doctorId) {
                return Result.fail("Selected doctor schedule is not active.");
            }
            if (schedule.dayOfWeek != dayOfWeek) {
                return Result.fail("Doctor is only scheduled on " + schedule.dayLabel() + " for this slot.");
            }
            if (!ScheduleValidator.isTimeWithinSlot(preferredTime, schedule.startTime, schedule.endTime)) {
                return Result.fail("Preferred time must be between " + schedule.startTime
                        + " and " + schedule.endTime + ".");
            }
        }

        SQLiteDatabase db = db();
        long now = System.currentTimeMillis();
        String normPhone = Validator.normalizePhone(patientPhone);
        QueuePriority priority = isPwd ? QueuePriority.PWD
                : (isSeniorCitizen ? QueuePriority.SENIOR_CITIZEN : QueuePriority.REGULAR);

        db.beginTransaction();
        try {
            long patientId;
            if (existingPatientId != null && existingPatientId > 0) {
                patientId = existingPatientId;
            } else {
                ContentValues pcv = new ContentValues();
                pcv.put("full_name", patientName.trim());
                pcv.put("phone", normPhone);
                pcv.put("email", emptyToNull(patientEmail));
                pcv.put("is_pwd", isPwd ? 1 : 0);
                pcv.put("is_senior_citizen", isSeniorCitizen ? 1 : 0);
                pcv.put("active", 1);
                pcv.put("created_at", now);
                patientId = db.insertOrThrow(T_PATIENTS, null, pcv);
            }

            // Duplicate check: same patient, doctor, and date with active appointment
            long dupCount = DatabaseUtils.longForQuery(db,
                    "SELECT COUNT(*) FROM " + T_APPOINTMENTS
                            + " WHERE patient_id = ? AND doctor_id = ? AND appointment_date = ? "
                            + "AND status IN ('PENDING','ACCEPTED','RESCHEDULED')",
                    new String[]{String.valueOf(patientId), String.valueOf(doctorId), appointmentDate.trim()});
            if (dupCount > 0) {
                return Result.fail("You already have an active appointment request with this doctor on "
                        + appointmentDate.trim() + ".");
            }

            // Doctor daily capacity check
            int activeCount = (int) DatabaseUtils.longForQuery(db,
                    "SELECT COUNT(*) FROM " + T_APPOINTMENTS
                            + " WHERE doctor_id = ? AND appointment_date = ? "
                            + "AND status IN ('PENDING','ACCEPTED','RESCHEDULED')",
                    new String[]{String.valueOf(doctorId), appointmentDate.trim()});
            String capErr = ScheduleValidator.validateCapacity(activeCount, doctor.dailyPatientLimit);
            if (capErr != null) {
                return Result.fail(capErr);
            }

            int nextSeq = (int) DatabaseUtils.longForQuery(db,
                    "SELECT COALESCE(MAX(queue_seq), 0) + 1 FROM " + T_APPOINTMENTS
                            + " WHERE appointment_date = ?",
                    new String[]{appointmentDate.trim()});
            String queueNumber = formatQueueNumber(appointmentDate.trim(), nextSeq, priority);

            ContentValues acv = new ContentValues();
            acv.put("queue_number", queueNumber);
            acv.put("queue_seq", nextSeq);
            acv.put("patient_id", patientId);
            acv.put("service_id", serviceId);
            acv.put("doctor_id", doctorId);
            if (scheduleId != null) acv.put("schedule_id", scheduleId);
            acv.put("appointment_date", appointmentDate.trim());
            acv.put("preferred_time", preferredTime.trim());
            acv.put("status", AppointmentStatus.PENDING.name());
            acv.put("priority", priority.name());
            acv.put("priority_rank", priority.rank);
            acv.put("reason", emptyToNull(reason));
            acv.put("emergency_flag", 0);
            acv.put("created_at", now);
            acv.put("updated_at", now);

            long apptId = db.insertOrThrow(T_APPOINTMENTS, null, acv);
            insertNotification(db, patientId, apptId,
                    "Appointment Request Received",
                    "Your request for " + service.name + " with " + doctor.fullName
                            + " on " + appointmentDate.trim() + " is PENDING. Queue #: " + queueNumber,
                    PatientNotification.TYPE_STATUS_UPDATE, now);

            db.setTransactionSuccessful();
            return Result.ok(new SubmissionResult(getAppointmentById(apptId), screening));
        } finally {
            db.endTransaction();
        }
    }

    /** Tracks an appointment request by its assigned queue number. */
    public Appointment trackAppointmentByQueueNumber(String queueNumber) {
        if (Validator.isBlank(queueNumber)) return null;
        try (Cursor c = db().rawQuery(APPOINTMENT_SELECT + " WHERE a.queue_number = ?",
                new String[]{queueNumber.trim().toUpperCase(Locale.ROOT)})) {
            return c.moveToFirst() ? readAppointment(c) : null;
        }
    }

    public List<Appointment> getAppointmentsForPatient(long patientId) {
        List<Appointment> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                APPOINTMENT_SELECT + " WHERE a.patient_id = ? ORDER BY a.created_at DESC",
                new String[]{String.valueOf(patientId)})) {
            while (c.moveToNext()) list.add(readAppointment(c));
        }
        return list;
    }

    public Result<Void> cancelAppointment(long appointmentId, String reason) {
        return updateAppointmentStatus(appointmentId, AppointmentStatus.CANCELLED, reason,
                "Appointment Cancelled",
                "Your appointment has been cancelled."
                        + (Validator.isBlank(reason) ? "" : " Reason: " + reason.trim()),
                PatientNotification.TYPE_STATUS_UPDATE, true);
    }

    public List<PatientNotification> getNotificationsForPatient(long patientId) {
        List<PatientNotification> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                "SELECT id, patient_id, appointment_id, title, message, type, is_read, created_at "
                        + "FROM " + T_NOTIFICATIONS + " WHERE patient_id = ? ORDER BY created_at DESC",
                new String[]{String.valueOf(patientId)})) {
            while (c.moveToNext()) {
                list.add(new PatientNotification(
                        c.getLong(0), c.getLong(1),
                        c.isNull(2) ? null : c.getLong(2),
                        c.getString(3), c.getString(4), c.getString(5),
                        c.getInt(6) == 1, c.getLong(7)));
            }
        }
        return list;
    }

    public void markNotificationRead(long notificationId) {
        ContentValues cv = new ContentValues();
        cv.put("is_read", 1);
        db().update(T_NOTIFICATIONS, cv, "id = ?", new String[]{String.valueOf(notificationId)});
    }

    // ------------------------------------------------------------------------------------
    // Staff Module
    // ------------------------------------------------------------------------------------

    /** All incoming PENDING requests ordered by priority (PWD/Senior/ER first), then submission time. */
    public List<Appointment> getIncomingRequests() {
        List<Appointment> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                APPOINTMENT_SELECT + " WHERE a.status = 'PENDING' "
                        + "ORDER BY a.priority_rank DESC, a.created_at ASC", null)) {
            while (c.moveToNext()) list.add(readAppointment(c));
        }
        return list;
    }

    public Result<Void> acceptAppointment(long appointmentId, String note) {
        return updateAppointmentStatus(appointmentId, AppointmentStatus.ACCEPTED, note,
                "Appointment Accepted",
                "Your appointment request has been ACCEPTED."
                        + (Validator.isBlank(note) ? "" : " Note: " + note.trim()),
                PatientNotification.TYPE_STATUS_UPDATE, false);
    }

    public Result<Void> declineAppointment(long appointmentId, String reason) {
        return updateAppointmentStatus(appointmentId, AppointmentStatus.DECLINED, reason,
                "Appointment Declined",
                "Your appointment request has been DECLINED."
                        + (Validator.isBlank(reason) ? "" : " Reason: " + reason.trim()),
                PatientNotification.TYPE_STATUS_UPDATE, false);
    }

    public Result<Void> rescheduleAppointment(long appointmentId, String newDate, String newTime,
                                              Long newScheduleId, String reason) {
        String err = firstError(Validator.appointmentDate(newDate), Validator.time24h(newTime));
        if (err != null) return Result.fail(err);
        if (!ScheduleValidator.isTimeWithinSlot(newTime,
                HospitalRules.OPD_OPEN_TIME, HospitalRules.OPD_CLOSE_TIME)) {
            return Result.fail("Rescheduled time must be within OPD hours (06:00 - 17:00).");
        }

        SQLiteDatabase db = db();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            Appointment appt = getAppointmentById(appointmentId);
            if (appt == null) return Result.fail("Appointment not found.");

            ContentValues cv = new ContentValues();
            cv.put("appointment_date", newDate.trim());
            cv.put("preferred_time", newTime.trim());
            if (newScheduleId != null) cv.put("schedule_id", newScheduleId);
            cv.put("status", AppointmentStatus.RESCHEDULED.name());
            if (!Validator.isBlank(reason)) cv.put("notes", reason.trim());
            cv.put("updated_at", now);
            db.update(T_APPOINTMENTS, cv, "id = ?", new String[]{String.valueOf(appointmentId)});

            insertNotification(db, appt.patientId, appointmentId,
                    "Appointment Rescheduled",
                    "Your appointment (" + appt.queueNumber + ") has been rescheduled to "
                            + newDate.trim() + " at " + newTime.trim() + "."
                            + (Validator.isBlank(reason) ? "" : " Reason: " + reason.trim()),
                    PatientNotification.TYPE_STATUS_UPDATE, now);
            db.setTransactionSuccessful();
            return Result.ok(null);
        } finally {
            db.endTransaction();
        }
    }

    /** Ordered outpatient queue for a specific date (higher priority served first, then queue sequence). */
    public List<QueueEntry> getQueueForDate(String date) {
        List<QueueEntry> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                APPOINTMENT_SELECT + " WHERE a.appointment_date = ? "
                        + "AND a.status IN ('PENDING','ACCEPTED','RESCHEDULED') "
                        + "ORDER BY a.priority_rank DESC, a.queue_seq ASC",
                new String[]{date.trim()})) {
            int pos = 1;
            while (c.moveToNext()) {
                Appointment a = readAppointment(c);
                list.add(new QueueEntry(pos++, a.id, a.queueNumber, a.queueSequence,
                        a.patientId, a.patientName, a.patientPhone, a.serviceName,
                        a.doctorName, a.appointmentDate, a.preferredTime,
                        a.status, a.priority, a.emergencyFlag));
            }
        }
        return list;
    }

    /** Voids a no-show from the queue and notifies the patient. */
    public Result<Void> voidNoShow(long appointmentId, String note) {
        SQLiteDatabase db = db();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            Appointment appt = getAppointmentById(appointmentId);
            if (appt == null) return Result.fail("Appointment not found.");
            if (!appt.status.isActiveInQueue()) {
                return Result.fail("Only active queued appointments can be voided as no-show.");
            }
            ContentValues cv = new ContentValues();
            cv.put("status", AppointmentStatus.NO_SHOW.name());
            cv.put("notes", Validator.isBlank(note) ? "Voided as no-show" : note.trim());
            cv.put("updated_at", now);
            db.update(T_APPOINTMENTS, cv, "id = ?", new String[]{String.valueOf(appointmentId)});

            insertNotification(db, appt.patientId, appointmentId,
                    "Queue Number Voided (No-Show)",
                    "Queue # " + appt.queueNumber + " has been voided due to no-show. Please submit a new request to rebook.",
                    PatientNotification.TYPE_NO_SHOW_VOID, now);
            db.setTransactionSuccessful();
            return Result.ok(null);
        } finally {
            db.endTransaction();
        }
    }

    /** Updates a doctor's schedule and sends notifications to every affected patient. */
    public Result<Integer> updateScheduleAndNotify(long scheduleId, int dayOfWeek, String startTime,
                                                   String endTime, boolean byAppointment,
                                                   String room, boolean active, String changeReason) {
        String err = firstError(
                Validator.dayOfWeek(dayOfWeek),
                Validator.time24h(startTime),
                Validator.time24h(endTime));
        if (err != null) return Result.fail(err);
        if (!ScheduleValidator.isWithinOpdHours(startTime, endTime)) {
            return Result.fail("Schedule must fall within OPD operating hours (06:00 - 17:00).");
        }

        SQLiteDatabase db = db();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            DoctorSchedule existing = getScheduleById(scheduleId);
            if (existing == null) return Result.fail("Schedule not found.");

            ContentValues cv = new ContentValues();
            cv.put("day_of_week", dayOfWeek);
            cv.put("start_time", startTime.trim());
            cv.put("end_time", endTime.trim());
            cv.put("by_appointment", byAppointment ? 1 : 0);
            cv.put("room", emptyToNull(room));
            cv.put("active", active ? 1 : 0);
            if (!Validator.isBlank(changeReason)) cv.put("notes", changeReason.trim());
            db.update(T_SCHEDULES, cv, "id = ?", new String[]{String.valueOf(scheduleId)});

            // Notify all affected active appointments on this schedule (or same doctor if schedule deactivated)
            int notified = 0;
            String sql = "SELECT id, patient_id, queue_number, appointment_date FROM " + T_APPOINTMENTS
                    + " WHERE schedule_id = ? AND status IN ('PENDING','ACCEPTED','RESCHEDULED')";
            try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(scheduleId)})) {
                while (c.moveToNext()) {
                    long apptId = c.getLong(0);
                    long patientId = c.getLong(1);
                    String qNum = c.getString(2);
                    String date = c.getString(3);
                    String statusMsg = active
                            ? "Updated hours: " + startTime.trim() + " - " + endTime.trim()
                            : "This clinic slot has been temporarily deactivated.";
                    String reasonSuffix = Validator.isBlank(changeReason) ? "" : " Reason: " + changeReason.trim();
                    insertNotification(db, patientId, apptId,
                            "Doctor Schedule Changed",
                            existing.doctorName + "'s schedule affecting your appointment (" + qNum
                                    + " on " + date + ") has changed. " + statusMsg + reasonSuffix,
                            PatientNotification.TYPE_SCHEDULE_CHANGE, now);
                    notified++;
                }
            }
            db.setTransactionSuccessful();
            return Result.ok(notified);
        } finally {
            db.endTransaction();
        }
    }

    // ------------------------------------------------------------------------------------
    // Doctors Module
    // ------------------------------------------------------------------------------------

    /** Returns today's patient list for a doctor, ordered by priority and queue sequence. */
    public List<QueueEntry> getTodaysPatientsForDoctor(long doctorId, String date) {
        List<QueueEntry> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                APPOINTMENT_SELECT + " WHERE a.doctor_id = ? AND a.appointment_date = ? "
                        + "AND a.status IN ('PENDING','ACCEPTED','RESCHEDULED') "
                        + "ORDER BY a.priority_rank DESC, a.queue_seq ASC",
                new String[]{String.valueOf(doctorId), date.trim()})) {
            int pos = 1;
            while (c.moveToNext()) {
                Appointment a = readAppointment(c);
                list.add(new QueueEntry(pos++, a.id, a.queueNumber, a.queueSequence,
                        a.patientId, a.patientName, a.patientPhone, a.serviceName,
                        a.doctorName, a.appointmentDate, a.preferredTime,
                        a.status, a.priority, a.emergencyFlag));
            }
        }
        return list;
    }

    /** Allows a doctor (or admin) to choose how many patients the doctor can take per day. */
    public Result<Void> updateDoctorDailyLimit(long doctorId, int dailyLimit) {
        String err = Validator.doctorDailyLimit(dailyLimit);
        if (err != null) return Result.fail(err);
        ContentValues cv = new ContentValues();
        cv.put("daily_patient_limit", dailyLimit);
        int rows = db().update(T_DOCTORS, cv, "id = ?", new String[]{String.valueOf(doctorId)});
        return rows > 0 ? Result.ok(null) : Result.fail("Doctor not found.");
    }

    public int getRemainingCapacityForDoctor(long doctorId, String date) {
        Doctor doctor = getDoctorById(doctorId);
        if (doctor == null) return 0;
        int used = (int) DatabaseUtils.longForQuery(db(),
                "SELECT COUNT(*) FROM " + T_APPOINTMENTS
                        + " WHERE doctor_id = ? AND appointment_date = ? "
                        + "AND status IN ('PENDING','ACCEPTED','RESCHEDULED')",
                new String[]{String.valueOf(doctorId), date.trim()});
        return Math.max(0, doctor.dailyPatientLimit - used);
    }

    // ------------------------------------------------------------------------------------
    // Admin Module: Priority, ER Transfer, Reports
    // ------------------------------------------------------------------------------------

    /** Sets queue priority (e.g. PWD, Senior Citizen, Regular, Emergency) for an appointment. */
    public Result<Void> setQueuePriority(long appointmentId, QueuePriority priority, String note) {
        if (priority == null) return Result.fail("Priority is required.");
        SQLiteDatabase db = db();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            Appointment appt = getAppointmentById(appointmentId);
            if (appt == null) return Result.fail("Appointment not found.");

            ContentValues cv = new ContentValues();
            cv.put("priority", priority.name());
            cv.put("priority_rank", priority.rank);
            if (!Validator.isBlank(note)) cv.put("notes", note.trim());
            cv.put("updated_at", now);
            db.update(T_APPOINTMENTS, cv, "id = ?", new String[]{String.valueOf(appointmentId)});

            insertNotification(db, appt.patientId, appointmentId,
                    "Queue Priority Updated",
                    "Queue # " + appt.queueNumber + " priority is now set to " + priority.label + ".",
                    PatientNotification.TYPE_QUEUE_PRIORITY, now);
            db.setTransactionSuccessful();
            return Result.ok(null);
        } finally {
            db.endTransaction();
        }
    }

    /** Transfers an emergency case out of the OPD queue directly to the Emergency Room (ER). */
    public Result<Void> transferToEmergencyRoom(long appointmentId, String note) {
        SQLiteDatabase db = db();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            Appointment appt = getAppointmentById(appointmentId);
            if (appt == null) return Result.fail("Appointment not found.");

            ContentValues cv = new ContentValues();
            cv.put("status", AppointmentStatus.ER_TRANSFER.name());
            cv.put("priority", QueuePriority.EMERGENCY.name());
            cv.put("priority_rank", QueuePriority.EMERGENCY.rank);
            cv.put("emergency_flag", 1);
            cv.put("notes", Validator.isBlank(note) ? "Transferred to Emergency Room (ER)" : note.trim());
            cv.put("updated_at", now);
            db.update(T_APPOINTMENTS, cv, "id = ?", new String[]{String.valueOf(appointmentId)});

            insertNotification(db, appt.patientId, appointmentId,
                    "Transferred to Emergency Room (ER)",
                    HospitalRules.ER_DIRECTIVE + " (Ref: " + appt.queueNumber + ")",
                    PatientNotification.TYPE_ER_TRANSFER, now);
            db.setTransactionSuccessful();
            return Result.ok(null);
        } finally {
            db.endTransaction();
        }
    }

    /** Generates a summary report on appointments and queue metrics across a date range. */
    public AppointmentReport getAppointmentReport(String startDate, String endDate) {
        int total = 0, pending = 0, accepted = 0, declined = 0;
        int rescheduled = 0, cancelled = 0, noShow = 0, erTransfer = 0;
        int regular = 0, senior = 0, pwd = 0, emergency = 0;
        int activeQueue = 0;
        Map<String, Integer> byService = new LinkedHashMap<>();

        String sql = "SELECT a.status, a.priority, s.name FROM " + T_APPOINTMENTS + " a "
                + "JOIN " + T_SERVICES + " s ON s.id = a.service_id "
                + "WHERE a.appointment_date BETWEEN ? AND ?";
        try (Cursor c = db().rawQuery(sql, new String[]{startDate.trim(), endDate.trim()})) {
            while (c.moveToNext()) {
                total++;
                AppointmentStatus status = AppointmentStatus.valueOf(c.getString(0));
                QueuePriority priority = QueuePriority.valueOf(c.getString(1));
                String serviceName = c.getString(2);

                switch (status) {
                    case PENDING: pending++; break;
                    case ACCEPTED: accepted++; break;
                    case DECLINED: declined++; break;
                    case RESCHEDULED: rescheduled++; break;
                    case CANCELLED: cancelled++; break;
                    case NO_SHOW: noShow++; break;
                    case ER_TRANSFER: erTransfer++; break;
                }
                if (status.isActiveInQueue()) activeQueue++;

                switch (priority) {
                    case REGULAR: regular++; break;
                    case SENIOR_CITIZEN: senior++; break;
                    case PWD: pwd++; break;
                    case EMERGENCY: emergency++; break;
                }
                Integer prev = byService.get(serviceName);
                byService.put(serviceName, prev == null ? 1 : prev + 1);
            }
        }
        int estWait = activeQueue * HospitalRules.DEFAULT_CONSULTATION_MINUTES;
        return new AppointmentReport(startDate, endDate, total, pending, accepted, declined,
                rescheduled, cancelled, noShow, erTransfer,
                regular, senior, pwd, emergency,
                activeQueue, estWait, byService);
    }

    // ------------------------------------------------------------------------------------
    // Admin CRUD: Patients
    // ------------------------------------------------------------------------------------

    public Result<Long> addPatient(String fullName, String phone, String email, String address,
                                   String dateOfBirth, boolean isPwd, boolean isSeniorCitizen) {
        String err = firstError(Validator.fullName(fullName), Validator.phone(phone),
                Validator.emailOptional(email));
        if (err != null) return Result.fail(err);

        ContentValues cv = new ContentValues();
        cv.put("full_name", fullName.trim());
        cv.put("phone", Validator.normalizePhone(phone));
        cv.put("email", emptyToNull(email));
        cv.put("address", emptyToNull(address));
        cv.put("date_of_birth", emptyToNull(dateOfBirth));
        cv.put("is_pwd", isPwd ? 1 : 0);
        cv.put("is_senior_citizen", isSeniorCitizen ? 1 : 0);
        cv.put("active", 1);
        cv.put("created_at", System.currentTimeMillis());
        return Result.ok(db().insertOrThrow(T_PATIENTS, null, cv));
    }

    public Result<Void> updatePatient(long patientId, String fullName, String phone, String email,
                                      String address, String dateOfBirth,
                                      boolean isPwd, boolean isSeniorCitizen, boolean active) {
        String err = firstError(Validator.fullName(fullName), Validator.phone(phone),
                Validator.emailOptional(email));
        if (err != null) return Result.fail(err);

        ContentValues cv = new ContentValues();
        cv.put("full_name", fullName.trim());
        cv.put("phone", Validator.normalizePhone(phone));
        cv.put("email", emptyToNull(email));
        cv.put("address", emptyToNull(address));
        cv.put("date_of_birth", emptyToNull(dateOfBirth));
        cv.put("is_pwd", isPwd ? 1 : 0);
        cv.put("is_senior_citizen", isSeniorCitizen ? 1 : 0);
        cv.put("active", active ? 1 : 0);
        int rows = db().update(T_PATIENTS, cv, "id = ?", new String[]{String.valueOf(patientId)});
        return rows > 0 ? Result.ok(null) : Result.fail("Patient not found.");
    }

    public Result<Void> removePatient(long patientId) {
        int rows = db().delete(T_PATIENTS, "id = ?", new String[]{String.valueOf(patientId)});
        return rows > 0 ? Result.ok(null) : Result.fail("Patient not found.");
    }

    public List<Patient> getAllPatients() {
        List<Patient> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                "SELECT id, user_id, full_name, phone, email, address, date_of_birth, "
                        + "is_pwd, is_senior_citizen, active, created_at FROM " + T_PATIENTS
                        + " ORDER BY full_name ASC", null)) {
            while (c.moveToNext()) list.add(readPatient(c));
        }
        return list;
    }

    public Patient getPatientById(long patientId) {
        try (Cursor c = db().rawQuery(
                "SELECT id, user_id, full_name, phone, email, address, date_of_birth, "
                        + "is_pwd, is_senior_citizen, active, created_at FROM " + T_PATIENTS
                        + " WHERE id = ?", new String[]{String.valueOf(patientId)})) {
            return c.moveToFirst() ? readPatient(c) : null;
        }
    }

    // ------------------------------------------------------------------------------------
    // Admin CRUD: Doctors
    // ------------------------------------------------------------------------------------

    public Result<Long> addDoctor(String fullName, String specialty, String licenseNumber,
                                  String phone, int dailyPatientLimit) {
        String err = firstError(Validator.fullName(fullName), Validator.specialty(specialty),
                Validator.doctorDailyLimit(dailyPatientLimit));
        if (err != null) return Result.fail(err);

        ContentValues cv = new ContentValues();
        cv.put("full_name", fullName.trim());
        cv.put("specialty", specialty.trim());
        cv.put("license_number", emptyToNull(licenseNumber));
        cv.put("phone", Validator.isBlank(phone) ? null : Validator.normalizePhone(phone));
        cv.put("daily_patient_limit", dailyPatientLimit);
        cv.put("active", 1);
        cv.put("created_at", System.currentTimeMillis());
        return Result.ok(db().insertOrThrow(T_DOCTORS, null, cv));
    }

    public Result<Void> updateDoctor(long doctorId, String fullName, String specialty,
                                     String licenseNumber, String phone,
                                     int dailyPatientLimit, boolean active) {
        String err = firstError(Validator.fullName(fullName), Validator.specialty(specialty),
                Validator.doctorDailyLimit(dailyPatientLimit));
        if (err != null) return Result.fail(err);

        ContentValues cv = new ContentValues();
        cv.put("full_name", fullName.trim());
        cv.put("specialty", specialty.trim());
        cv.put("license_number", emptyToNull(licenseNumber));
        cv.put("phone", Validator.isBlank(phone) ? null : Validator.normalizePhone(phone));
        cv.put("daily_patient_limit", dailyPatientLimit);
        cv.put("active", active ? 1 : 0);
        int rows = db().update(T_DOCTORS, cv, "id = ?", new String[]{String.valueOf(doctorId)});
        return rows > 0 ? Result.ok(null) : Result.fail("Doctor not found.");
    }

    public Result<Void> removeDoctor(long doctorId) {
        try {
            int rows = db().delete(T_DOCTORS, "id = ?", new String[]{String.valueOf(doctorId)});
            return rows > 0 ? Result.ok(null) : Result.fail("Doctor not found.");
        } catch (SQLiteConstraintException e) {
            return Result.fail("Cannot remove doctor with existing appointments. Deactivate instead.");
        }
    }

    public List<Doctor> getAllDoctors() {
        List<Doctor> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                "SELECT id, user_id, full_name, specialty, license_number, phone, "
                        + "daily_patient_limit, active, created_at FROM " + T_DOCTORS
                        + " ORDER BY full_name ASC", null)) {
            while (c.moveToNext()) list.add(readDoctor(c));
        }
        return list;
    }

    public List<Doctor> getActiveDoctors() {
        List<Doctor> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                "SELECT id, user_id, full_name, specialty, license_number, phone, "
                        + "daily_patient_limit, active, created_at FROM " + T_DOCTORS
                        + " WHERE active = 1 ORDER BY full_name ASC", null)) {
            while (c.moveToNext()) list.add(readDoctor(c));
        }
        return list;
    }

    public Doctor getDoctorById(long doctorId) {
        try (Cursor c = db().rawQuery(
                "SELECT id, user_id, full_name, specialty, license_number, phone, "
                        + "daily_patient_limit, active, created_at FROM " + T_DOCTORS
                        + " WHERE id = ?", new String[]{String.valueOf(doctorId)})) {
            return c.moveToFirst() ? readDoctor(c) : null;
        }
    }

    // ------------------------------------------------------------------------------------
    // Admin CRUD: Outpatient Services
    // ------------------------------------------------------------------------------------

    public Result<Long> addService(String name, String department, String description,
                                   int avgDurationMinutes) {
        String err = Validator.serviceName(name);
        if (err != null) return Result.fail(err);
        if (Validator.isBlank(department)) return Result.fail("Department is required.");
        if (avgDurationMinutes <= 0) return Result.fail("Duration must be positive.");

        try {
            ContentValues cv = new ContentValues();
            cv.put("name", name.trim());
            cv.put("department", department.trim());
            cv.put("description", emptyToNull(description));
            cv.put("avg_duration_minutes", avgDurationMinutes);
            cv.put("active", 1);
            cv.put("created_at", System.currentTimeMillis());
            return Result.ok(db().insertOrThrow(T_SERVICES, null, cv));
        } catch (SQLiteConstraintException e) {
            return Result.fail("A service with this name already exists.");
        }
    }

    public Result<Void> updateService(long serviceId, String name, String department,
                                      String description, int avgDurationMinutes, boolean active) {
        String err = Validator.serviceName(name);
        if (err != null) return Result.fail(err);
        if (Validator.isBlank(department)) return Result.fail("Department is required.");
        if (avgDurationMinutes <= 0) return Result.fail("Duration must be positive.");

        try {
            ContentValues cv = new ContentValues();
            cv.put("name", name.trim());
            cv.put("department", department.trim());
            cv.put("description", emptyToNull(description));
            cv.put("avg_duration_minutes", avgDurationMinutes);
            cv.put("active", active ? 1 : 0);
            int rows = db().update(T_SERVICES, cv, "id = ?", new String[]{String.valueOf(serviceId)});
            return rows > 0 ? Result.ok(null) : Result.fail("Service not found.");
        } catch (SQLiteConstraintException e) {
            return Result.fail("A service with this name already exists.");
        }
    }

    public Result<Void> removeService(long serviceId) {
        try {
            int rows = db().delete(T_SERVICES, "id = ?", new String[]{String.valueOf(serviceId)});
            return rows > 0 ? Result.ok(null) : Result.fail("Service not found.");
        } catch (SQLiteConstraintException e) {
            return Result.fail("Cannot remove service referenced by appointments. Deactivate instead.");
        }
    }

    public List<OutpatientService> getActiveServices() {
        List<OutpatientService> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                "SELECT id, name, department, description, avg_duration_minutes, active, created_at "
                        + "FROM " + T_SERVICES + " WHERE active = 1 ORDER BY name ASC", null)) {
            while (c.moveToNext()) list.add(readService(c));
        }
        return list;
    }

    public List<OutpatientService> getAllServices() {
        List<OutpatientService> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                "SELECT id, name, department, description, avg_duration_minutes, active, created_at "
                        + "FROM " + T_SERVICES + " ORDER BY name ASC", null)) {
            while (c.moveToNext()) list.add(readService(c));
        }
        return list;
    }

    public OutpatientService getServiceById(long serviceId) {
        try (Cursor c = db().rawQuery(
                "SELECT id, name, department, description, avg_duration_minutes, active, created_at "
                        + "FROM " + T_SERVICES + " WHERE id = ?", new String[]{String.valueOf(serviceId)})) {
            return c.moveToFirst() ? readService(c) : null;
        }
    }

    // ------------------------------------------------------------------------------------
    // Admin CRUD: Doctor Schedules
    // ------------------------------------------------------------------------------------

    public Result<Long> addSchedule(long doctorId, long serviceId, int dayOfWeek,
                                    String startTime, String endTime, boolean byAppointment,
                                    String room, String notes) {
        String err = firstError(
                Validator.dayOfWeek(dayOfWeek),
                Validator.time24h(startTime),
                Validator.time24h(endTime));
        if (err != null) return Result.fail(err);
        if (!ScheduleValidator.isWithinOpdHours(startTime, endTime)) {
            return Result.fail("Clinic hours must be within OPD hours (06:00 - 17:00).");
        }

        // Prevent overlapping schedules for the same doctor on the same day
        try (Cursor c = db().rawQuery(
                "SELECT start_time, end_time FROM " + T_SCHEDULES
                        + " WHERE doctor_id = ? AND day_of_week = ? AND active = 1",
                new String[]{String.valueOf(doctorId), String.valueOf(dayOfWeek)})) {
            while (c.moveToNext()) {
                if (ScheduleValidator.timesOverlap(startTime, endTime, c.getString(0), c.getString(1))) {
                    return Result.fail("Overlaps with existing doctor schedule ("
                            + c.getString(0) + " - " + c.getString(1) + ").");
                }
            }
        }

        ContentValues cv = new ContentValues();
        cv.put("doctor_id", doctorId);
        cv.put("service_id", serviceId);
        cv.put("day_of_week", dayOfWeek);
        cv.put("start_time", startTime.trim());
        cv.put("end_time", endTime.trim());
        cv.put("by_appointment", byAppointment ? 1 : 0);
        cv.put("room", emptyToNull(room));
        cv.put("active", 1);
        cv.put("notes", emptyToNull(notes));
        return Result.ok(db().insertOrThrow(T_SCHEDULES, null, cv));
    }

    public Result<Void> removeSchedule(long scheduleId) {
        int rows = db().delete(T_SCHEDULES, "id = ?", new String[]{String.valueOf(scheduleId)});
        return rows > 0 ? Result.ok(null) : Result.fail("Schedule not found.");
    }

    public List<DoctorSchedule> getAllSchedules() {
        List<DoctorSchedule> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(SCHEDULE_SELECT
                + " ORDER BY d.full_name ASC, s.day_of_week ASC, s.start_time ASC", null)) {
            while (c.moveToNext()) list.add(readSchedule(c));
        }
        return list;
    }

    public List<DoctorSchedule> getSchedulesForDoctor(long doctorId) {
        List<DoctorSchedule> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(SCHEDULE_SELECT
                + " WHERE s.doctor_id = ? AND s.active = 1 ORDER BY s.day_of_week ASC, s.start_time ASC",
                new String[]{String.valueOf(doctorId)})) {
            while (c.moveToNext()) list.add(readSchedule(c));
        }
        return list;
    }

    public List<DoctorSchedule> getSchedulesForService(long serviceId) {
        List<DoctorSchedule> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(SCHEDULE_SELECT
                + " WHERE s.service_id = ? AND s.active = 1 ORDER BY s.day_of_week ASC, s.start_time ASC",
                new String[]{String.valueOf(serviceId)})) {
            while (c.moveToNext()) list.add(readSchedule(c));
        }
        return list;
    }

    public DoctorSchedule getScheduleById(long scheduleId) {
        try (Cursor c = db().rawQuery(SCHEDULE_SELECT + " WHERE s.id = ?",
                new String[]{String.valueOf(scheduleId)})) {
            return c.moveToFirst() ? readSchedule(c) : null;
        }
    }

    // ------------------------------------------------------------------------------------
    // Admin CRUD: Appointments
    // ------------------------------------------------------------------------------------

    public List<Appointment> getAllAppointments() {
        List<Appointment> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(
                APPOINTMENT_SELECT + " ORDER BY a.appointment_date DESC, a.priority_rank DESC, a.queue_seq ASC",
                null)) {
            while (c.moveToNext()) list.add(readAppointment(c));
        }
        return list;
    }

    public Appointment getAppointmentById(long appointmentId) {
        try (Cursor c = db().rawQuery(APPOINTMENT_SELECT + " WHERE a.id = ?",
                new String[]{String.valueOf(appointmentId)})) {
            return c.moveToFirst() ? readAppointment(c) : null;
        }
    }

    public Result<Void> removeAppointment(long appointmentId) {
        int rows = db().delete(T_APPOINTMENTS, "id = ?", new String[]{String.valueOf(appointmentId)});
        return rows > 0 ? Result.ok(null) : Result.fail("Appointment not found.");
    }

    // ------------------------------------------------------------------------------------
    // Internal helpers
    // ------------------------------------------------------------------------------------

    private Result<Void> updateAppointmentStatus(long appointmentId, AppointmentStatus newStatus,
                                                 String note, String notifTitle, String notifMessage,
                                                 String notifType, boolean requireCancellable) {
        SQLiteDatabase db = db();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            Appointment appt = getAppointmentById(appointmentId);
            if (appt == null) return Result.fail("Appointment not found.");
            if (requireCancellable && !appt.status.canCancel()) {
                return Result.fail("This appointment can no longer be cancelled.");
            }
            ContentValues cv = new ContentValues();
            cv.put("status", newStatus.name());
            if (!Validator.isBlank(note)) cv.put("notes", note.trim());
            cv.put("updated_at", now);
            db.update(T_APPOINTMENTS, cv, "id = ?", new String[]{String.valueOf(appointmentId)});

            insertNotification(db, appt.patientId, appointmentId, notifTitle, notifMessage, notifType, now);
            db.setTransactionSuccessful();
            return Result.ok(null);
        } finally {
            db.endTransaction();
        }
    }

    private void insertNotification(SQLiteDatabase db, long patientId, Long appointmentId,
                                    String title, String message, String type, long now) {
        ContentValues cv = new ContentValues();
        cv.put("patient_id", patientId);
        if (appointmentId != null) cv.put("appointment_id", appointmentId);
        cv.put("title", title);
        cv.put("message", message);
        cv.put("type", type);
        cv.put("is_read", 0);
        cv.put("created_at", now);
        db.insertOrThrow(T_NOTIFICATIONS, null, cv);
    }

    private static String formatQueueNumber(String date, int seq, QueuePriority priority) {
        String compactDate = date.replace("-", "");
        String prefix = priority.isPriorityLane() ? "P" : "Q";
        return String.format(Locale.US, "%s-%s-%03d", prefix, compactDate, seq);
    }

    private static final String SCHEDULE_SELECT =
            "SELECT s.id, s.doctor_id, d.full_name, d.specialty, s.service_id, sv.name, "
                    + "s.day_of_week, s.start_time, s.end_time, s.by_appointment, s.room, s.active, s.notes "
                    + "FROM " + T_SCHEDULES + " s "
                    + "JOIN " + T_DOCTORS + " d ON d.id = s.doctor_id "
                    + "JOIN " + T_SERVICES + " sv ON sv.id = s.service_id";

    private static final String APPOINTMENT_SELECT =
            "SELECT a.id, a.queue_number, a.queue_seq, a.patient_id, p.full_name, p.phone, "
                    + "a.service_id, sv.name, a.doctor_id, d.full_name, a.schedule_id, "
                    + "a.appointment_date, a.preferred_time, a.status, a.priority, "
                    + "a.reason, a.notes, a.emergency_flag, a.created_at, a.updated_at "
                    + "FROM " + T_APPOINTMENTS + " a "
                    + "JOIN " + T_PATIENTS + " p ON p.id = a.patient_id "
                    + "JOIN " + T_SERVICES + " sv ON sv.id = a.service_id "
                    + "JOIN " + T_DOCTORS + " d ON d.id = a.doctor_id";

    private static Patient readPatient(Cursor c) {
        return new Patient(c.getLong(0), c.isNull(1) ? null : c.getLong(1),
                c.getString(2), c.getString(3), c.getString(4), c.getString(5),
                c.getString(6), c.getInt(7) == 1, c.getInt(8) == 1,
                c.getInt(9) == 1, c.getLong(10));
    }

    private static Doctor readDoctor(Cursor c) {
        return new Doctor(c.getLong(0), c.isNull(1) ? null : c.getLong(1),
                c.getString(2), c.getString(3), c.getString(4), c.getString(5),
                c.getInt(6), c.getInt(7) == 1, c.getLong(8));
    }

    private static OutpatientService readService(Cursor c) {
        return new OutpatientService(c.getLong(0), c.getString(1), c.getString(2),
                c.getString(3), c.getInt(4), c.getInt(5) == 1, c.getLong(6));
    }

    private static DoctorSchedule readSchedule(Cursor c) {
        return new DoctorSchedule(c.getLong(0), c.getLong(1), c.getString(2), c.getString(3),
                c.getLong(4), c.getString(5), c.getInt(6), c.getString(7), c.getString(8),
                c.getInt(9) == 1, c.getString(10), c.getInt(11) == 1, c.getString(12));
    }

    private static Appointment readAppointment(Cursor c) {
        return new Appointment(c.getLong(0), c.getString(1), c.getInt(2),
                c.getLong(3), c.getString(4), c.getString(5),
                c.getLong(6), c.getString(7), c.getLong(8), c.getString(9),
                c.isNull(10) ? null : c.getLong(10),
                c.getString(11), c.getString(12),
                AppointmentStatus.valueOf(c.getString(13)),
                QueuePriority.valueOf(c.getString(14)),
                c.getString(15), c.getString(16), c.getInt(17) == 1,
                c.getLong(18), c.getLong(19));
    }

    private static String firstError(String... errors) {
        for (String e : errors) {
            if (e != null) return e;
        }
        return null;
    }

    private static String emptyToNull(String value) {
        return Validator.isBlank(value) ? null : value.trim();
    }
}
