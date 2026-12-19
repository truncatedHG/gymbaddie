package com.example.stmartincare.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.stmartincare.model.AppointmentStatus;
import com.example.stmartincare.model.HospitalRules;
import com.example.stmartincare.model.QueuePriority;
import com.example.stmartincare.model.Role;

/**
 * Centralized SQLite database schema for St. Martin Maternity & Pediatric Hospital
 * (St. Martin Care) outpatient appointment and service availability system.
 *
 * Tables:
 * - users: authentication accounts for PATIENT, STAFF, DOCTOR (admin is built-in)
 * - patients: patient demographic records and PWD/Senior Citizen flags
 * - doctors: physician profiles and configurable daily patient capacity
 * - services: outpatient specialties catalog (12 specialties seeded)
 * - doctor_schedules: doctor clinic days/hours within OPD operating hours (06:00-17:00)
 * - appointments: requests, queue numbers, status tracking, priority, ER flags
 * - notifications: patient alerts for status updates, schedule changes, ER transfers
 */
public class DBHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "stmartincare.db";
    private static final int DB_VERSION = 1;

    public static final String T_USERS = "users";
    public static final String T_PATIENTS = "patients";
    public static final String T_DOCTORS = "doctors";
    public static final String T_SERVICES = "services";
    public static final String T_SCHEDULES = "doctor_schedules";
    public static final String T_APPOINTMENTS = "appointments";
    public static final String T_NOTIFICATIONS = "notifications";

    public DBHelper(Context context) {
        this(context, DB_NAME);
    }

    /** @param name database file name, or null for an in-memory database (used in tests). */
    public DBHelper(Context context, String name) {
        super(context, name, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_USERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "role TEXT NOT NULL CHECK (role IN ('PATIENT','STAFF','DOCTOR','ADMIN')),"
                + "full_name TEXT NOT NULL,"
                + "username TEXT NOT NULL UNIQUE COLLATE NOCASE,"
                + "password_hash TEXT NOT NULL,"
                + "password_salt TEXT NOT NULL,"
                + "phone TEXT,"
                + "email TEXT,"
                + "linked_doctor_id INTEGER,"
                + "linked_patient_id INTEGER,"
                + "active INTEGER NOT NULL DEFAULT 1,"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_PATIENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "user_id INTEGER REFERENCES " + T_USERS + "(id) ON DELETE SET NULL,"
                + "full_name TEXT NOT NULL,"
                + "phone TEXT NOT NULL,"
                + "email TEXT,"
                + "address TEXT,"
                + "date_of_birth TEXT,"
                + "is_pwd INTEGER NOT NULL DEFAULT 0,"
                + "is_senior_citizen INTEGER NOT NULL DEFAULT 0,"
                + "active INTEGER NOT NULL DEFAULT 1,"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_DOCTORS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "user_id INTEGER REFERENCES " + T_USERS + "(id) ON DELETE SET NULL,"
                + "full_name TEXT NOT NULL,"
                + "specialty TEXT NOT NULL,"
                + "license_number TEXT,"
                + "phone TEXT,"
                + "daily_patient_limit INTEGER NOT NULL DEFAULT " + HospitalRules.DEFAULT_DOCTOR_DAILY_LIMIT
                + " CHECK (daily_patient_limit >= " + HospitalRules.MIN_DOCTOR_DAILY_LIMIT + "),"
                + "active INTEGER NOT NULL DEFAULT 1,"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_SERVICES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL UNIQUE COLLATE NOCASE,"
                + "department TEXT NOT NULL,"
                + "description TEXT,"
                + "avg_duration_minutes INTEGER NOT NULL DEFAULT " + HospitalRules.DEFAULT_CONSULTATION_MINUTES + ","
                + "active INTEGER NOT NULL DEFAULT 1,"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_SCHEDULES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "doctor_id INTEGER NOT NULL REFERENCES " + T_DOCTORS + "(id) ON DELETE CASCADE,"
                + "service_id INTEGER NOT NULL REFERENCES " + T_SERVICES + "(id) ON DELETE CASCADE,"
                + "day_of_week INTEGER NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),"
                + "start_time TEXT NOT NULL,"
                + "end_time TEXT NOT NULL,"
                + "by_appointment INTEGER NOT NULL DEFAULT 0,"
                + "room TEXT,"
                + "active INTEGER NOT NULL DEFAULT 1,"
                + "notes TEXT)");

        db.execSQL("CREATE TABLE " + T_APPOINTMENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "queue_number TEXT NOT NULL UNIQUE,"
                + "queue_seq INTEGER NOT NULL,"
                + "patient_id INTEGER NOT NULL REFERENCES " + T_PATIENTS + "(id) ON DELETE CASCADE,"
                + "service_id INTEGER NOT NULL REFERENCES " + T_SERVICES + "(id),"
                + "doctor_id INTEGER NOT NULL REFERENCES " + T_DOCTORS + "(id),"
                + "schedule_id INTEGER REFERENCES " + T_SCHEDULES + "(id) ON DELETE SET NULL,"
                + "appointment_date TEXT NOT NULL,"
                + "preferred_time TEXT NOT NULL,"
                + "status TEXT NOT NULL DEFAULT '" + AppointmentStatus.PENDING.name() + "' "
                + "CHECK (status IN ('PENDING','ACCEPTED','DECLINED','RESCHEDULED','CANCELLED','NO_SHOW','ER_TRANSFER')),"
                + "priority TEXT NOT NULL DEFAULT '" + QueuePriority.REGULAR.name() + "' "
                + "CHECK (priority IN ('REGULAR','SENIOR_CITIZEN','PWD','EMERGENCY')),"
                + "priority_rank INTEGER NOT NULL DEFAULT 0,"
                + "reason TEXT,"
                + "notes TEXT,"
                + "emergency_flag INTEGER NOT NULL DEFAULT 0,"
                + "created_at INTEGER NOT NULL,"
                + "updated_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_NOTIFICATIONS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "patient_id INTEGER NOT NULL REFERENCES " + T_PATIENTS + "(id) ON DELETE CASCADE,"
                + "appointment_id INTEGER REFERENCES " + T_APPOINTMENTS + "(id) ON DELETE SET NULL,"
                + "title TEXT NOT NULL,"
                + "message TEXT NOT NULL,"
                + "type TEXT NOT NULL,"
                + "is_read INTEGER NOT NULL DEFAULT 0,"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE INDEX idx_appointments_date ON " + T_APPOINTMENTS + "(appointment_date, priority_rank, queue_seq)");
        db.execSQL("CREATE INDEX idx_appointments_doctor_date ON " + T_APPOINTMENTS + "(doctor_id, appointment_date, status)");
        db.execSQL("CREATE INDEX idx_appointments_patient ON " + T_APPOINTMENTS + "(patient_id)");
        db.execSQL("CREATE INDEX idx_appointments_status ON " + T_APPOINTMENTS + "(status)");
        db.execSQL("CREATE INDEX idx_schedules_doctor ON " + T_SCHEDULES + "(doctor_id, day_of_week)");
        db.execSQL("CREATE INDEX idx_notifications_patient ON " + T_NOTIFICATIONS + "(patient_id, is_read)");

        seedDefaults(db);
    }

    /**
     * Seeds the 12 outpatient specialties of St. Martin Maternity & Pediatric Hospital,
     * sample physicians and clinic schedules, and starter accounts for Staff, Doctor, and Patient.
     */
    private void seedDefaults(SQLiteDatabase db) {
        long now = System.currentTimeMillis();

        // 12 Outpatient Specialties
        String[][] services = {
                {"Obstetrics & Gynecology (OB-GYN)", "Maternity", "Prenatal care, postnatal checkups, and women's health consultations.", "20"},
                {"Pediatrics", "Pediatrics", "General infant, child, and adolescent outpatient consultations.", "15"},
                {"Pediatric Immunization", "Pediatrics", "Routine childhood vaccinations and booster schedules.", "10"},
                {"Neonatology", "Maternity & Newborn", "Newborn follow-up care and growth monitoring.", "20"},
                {"Family Medicine", "OPD", "Comprehensive primary healthcare for all ages.", "15"},
                {"Internal Medicine", "OPD", "Adult medical consultations and chronic care follow-ups.", "20"},
                {"Cardiology", "Specialty Clinic", "Heart health evaluations and blood pressure management.", "20"},
                {"Dermatology", "Specialty Clinic", "Skin, hair, and nail outpatient consultations.", "15"},
                {"ENT (Ear, Nose, Throat)", "Specialty Clinic", "Ear, nose, throat, and sinus evaluations.", "15"},
                {"Ophthalmology", "Specialty Clinic", "Eye exams and outpatient vision care.", "15"},
                {"Dental Medicine", "Dental", "General dental checkups and preventive oral care.", "20"},
                {"Nutrition & Dietetics", "Support Services", "Maternal, pediatric, and therapeutic nutrition counseling.", "20"}
        };

        long[] serviceIds = new long[services.length];
        for (int i = 0; i < services.length; i++) {
            ContentValues cv = new ContentValues();
            cv.put("name", services[i][0]);
            cv.put("department", services[i][1]);
            cv.put("description", services[i][2]);
            cv.put("avg_duration_minutes", Integer.parseInt(services[i][3]));
            cv.put("active", 1);
            cv.put("created_at", now);
            serviceIds[i] = db.insertOrThrow(T_SERVICES, null, cv);
        }

        // Starter Staff account (staff / staff123)
        insertUser(db, Role.STAFF, "OPD Nurse Assistant", "staff", "staff123",
                "09170000001", "staff@stmartinhospital.local", null, null, now);

        // Sample Doctors & Schedules
        long doc1 = insertDoctor(db, "Dr. Maria Clara Santos", "Obstetrics & Gynecology (OB-GYN)",
                "PRC-0102341", "09171110001", 20, now);
        long doc1User = insertUser(db, Role.DOCTOR, "Dr. Maria Clara Santos", "dr.santos", "doctor123",
                "09171110001", "dr.santos@stmartinhospital.local", doc1, null, now);
        linkDoctorUser(db, doc1, doc1User);

        long doc2 = insertDoctor(db, "Dr. Jose Miguel Reyes", "Pediatrics",
                "PRC-0105678", "09171110002", 25, now);
        long doc3 = insertDoctor(db, "Dr. Elena Cruz", "Family Medicine",
                "PRC-0109912", "09171110003", 20, now);

        // Weekday schedules inside OPD 06:00-17:00
        insertSchedule(db, doc1, serviceIds[0], 1, "08:00", "12:00", false, "OPD Room 101", "Morning prenatal clinic");
        insertSchedule(db, doc1, serviceIds[0], 3, "08:00", "12:00", false, "OPD Room 101", "Morning OB-GYN clinic");
        insertSchedule(db, doc1, serviceIds[0], 5, "13:00", "16:30", true, "OPD Room 101", "By appointment");

        insertSchedule(db, doc2, serviceIds[1], 2, "07:00", "12:00", false, "Pedia Room 201", "Well-child checkups");
        insertSchedule(db, doc2, serviceIds[2], 4, "08:00", "12:00", false, "Pedia Room 202", "Immunization clinic");
        insertSchedule(db, doc2, serviceIds[1], 6, "08:00", "12:00", true, "Pedia Room 201", "Saturday by appointment");

        insertSchedule(db, doc3, serviceIds[4], 1, "06:30", "12:00", false, "OPD Room 104", "General outpatient");
        insertSchedule(db, doc3, serviceIds[4], 3, "13:00", "17:00", false, "OPD Room 104", "Afternoon clinic");

        // Starter Patient account (patient1 / patient123)
        ContentValues pcv = new ContentValues();
        pcv.put("full_name", "Ana Liza Mendoza");
        pcv.put("phone", "09172220001");
        pcv.put("email", "ana.mendoza@example.com");
        pcv.put("address", "Noveleta, Cavite");
        pcv.put("date_of_birth", "1996-05-14");
        pcv.put("is_pwd", 0);
        pcv.put("is_senior_citizen", 0);
        pcv.put("active", 1);
        pcv.put("created_at", now);
        long patientId = db.insertOrThrow(T_PATIENTS, null, pcv);

        long pUserId = insertUser(db, Role.PATIENT, "Ana Liza Mendoza", "patient1", "patient123",
                "09172220001", "ana.mendoza@example.com", null, patientId, now);
        ContentValues linkPatient = new ContentValues();
        linkPatient.put("user_id", pUserId);
        db.update(T_PATIENTS, linkPatient, "id = ?", new String[]{String.valueOf(patientId)});
    }

    private long insertUser(SQLiteDatabase db, Role role, String fullName, String username,
                            String password, String phone, String email,
                            Long doctorId, Long patientId, long now) {
        String salt = PasswordHasher.newSalt();
        ContentValues cv = new ContentValues();
        cv.put("role", role.name());
        cv.put("full_name", fullName);
        cv.put("username", username);
        cv.put("password_hash", PasswordHasher.hash(password, salt));
        cv.put("password_salt", salt);
        cv.put("phone", phone);
        cv.put("email", email);
        if (doctorId != null) cv.put("linked_doctor_id", doctorId);
        if (patientId != null) cv.put("linked_patient_id", patientId);
        cv.put("active", 1);
        cv.put("created_at", now);
        return db.insertOrThrow(T_USERS, null, cv);
    }

    private long insertDoctor(SQLiteDatabase db, String name, String specialty,
                              String license, String phone, int limit, long now) {
        ContentValues cv = new ContentValues();
        cv.put("full_name", name);
        cv.put("specialty", specialty);
        cv.put("license_number", license);
        cv.put("phone", phone);
        cv.put("daily_patient_limit", limit);
        cv.put("active", 1);
        cv.put("created_at", now);
        return db.insertOrThrow(T_DOCTORS, null, cv);
    }

    private void linkDoctorUser(SQLiteDatabase db, long doctorId, long userId) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        db.update(T_DOCTORS, cv, "id = ?", new String[]{String.valueOf(doctorId)});
    }

    private void insertSchedule(SQLiteDatabase db, long doctorId, long serviceId, int dayOfWeek,
                                String start, String end, boolean byAppointment,
                                String room, String notes) {
        ContentValues cv = new ContentValues();
        cv.put("doctor_id", doctorId);
        cv.put("service_id", serviceId);
        cv.put("day_of_week", dayOfWeek);
        cv.put("start_time", start);
        cv.put("end_time", end);
        cv.put("by_appointment", byAppointment ? 1 : 0);
        cv.put("room", room);
        cv.put("active", 1);
        cv.put("notes", notes);
        db.insertOrThrow(T_SCHEDULES, null, cv);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + T_NOTIFICATIONS);
        db.execSQL("DROP TABLE IF EXISTS " + T_APPOINTMENTS);
        db.execSQL("DROP TABLE IF EXISTS " + T_SCHEDULES);
        db.execSQL("DROP TABLE IF EXISTS " + T_SERVICES);
        db.execSQL("DROP TABLE IF EXISTS " + T_DOCTORS);
        db.execSQL("DROP TABLE IF EXISTS " + T_PATIENTS);
        db.execSQL("DROP TABLE IF EXISTS " + T_USERS);
        onCreate(db);
    }
}
