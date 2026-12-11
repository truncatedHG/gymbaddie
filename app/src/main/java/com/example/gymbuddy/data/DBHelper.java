package com.example.gymbuddy.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.ClassType;

/**
 * SQLite schema for GymBuddy.
 *
 * <ul>
 *   <li>users — members and trainers (the admin is hardcoded, not stored)</li>
 *   <li>classes — gym classes; trainer is auto-assigned by specialty</li>
 *   <li>enrollments — member ↔ class, with the enrollment fee paid</li>
 *   <li>attendance — one row per enrollment per session (Present/Absent)</li>
 *   <li>point_transactions — ledger of every credit-point change</li>
 * </ul>
 */
public class DBHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "gymbuddy.db";
    private static final int DB_VERSION = 1;

    // Tables
    public static final String T_USERS = "users";
    public static final String T_CLASSES = "classes";
    public static final String T_ENROLLMENTS = "enrollments";
    public static final String T_ATTENDANCE = "attendance";
    public static final String T_TRANSACTIONS = "point_transactions";

    // Point transaction types
    public static final String TX_SIGNUP_BONUS = "SIGNUP_BONUS";
    public static final String TX_ENROLLMENT_FEE = "ENROLLMENT_FEE";
    public static final String TX_SESSION_FEE = "SESSION_FEE";
    public static final String TX_SESSION_EARNING = "SESSION_EARNING";
    public static final String TX_REFUND = "REFUND";

    public DBHelper(Context context) {
        this(context, DB_NAME);
    }

    /** @param name database file name, or null for an in-memory database (tests). */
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
                + "role TEXT NOT NULL CHECK (role IN ('MEMBER','TRAINER')),"
                + "full_name TEXT NOT NULL,"
                + "username TEXT NOT NULL UNIQUE COLLATE NOCASE,"
                + "password_hash TEXT NOT NULL,"
                + "password_salt TEXT NOT NULL,"
                + "phone TEXT,"
                + "age INTEGER,"
                + "gender TEXT,"
                + "photo_path TEXT,"
                + "specialty TEXT,"
                + "points INTEGER NOT NULL DEFAULT 0 CHECK (points >= 0),"
                + "active INTEGER NOT NULL DEFAULT 1,"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_CLASSES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "class_type TEXT NOT NULL,"
                + "description TEXT,"
                + "trainer_id INTEGER REFERENCES " + T_USERS + "(id),"
                + "sessions_completed INTEGER NOT NULL DEFAULT 0,"
                + "status TEXT NOT NULL DEFAULT '" + ClassStatus.NOT_STARTED.name() + "',"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_ENROLLMENTS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "member_id INTEGER NOT NULL REFERENCES " + T_USERS + "(id),"
                + "class_id INTEGER NOT NULL REFERENCES " + T_CLASSES + "(id),"
                + "status TEXT NOT NULL CHECK (status IN ('ACTIVE','COMPLETED','CANCELLED')),"
                + "points_paid INTEGER NOT NULL,"
                + "sessions_attended INTEGER NOT NULL DEFAULT 0,"
                + "enrolled_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE " + T_ATTENDANCE + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "enrollment_id INTEGER NOT NULL REFERENCES " + T_ENROLLMENTS + "(id),"
                + "session_number INTEGER NOT NULL,"
                + "present INTEGER NOT NULL,"
                + "marked_by INTEGER REFERENCES " + T_USERS + "(id),"
                + "marked_at INTEGER NOT NULL,"
                + "UNIQUE (enrollment_id, session_number))");

        db.execSQL("CREATE TABLE " + T_TRANSACTIONS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "user_id INTEGER NOT NULL REFERENCES " + T_USERS + "(id),"
                + "amount INTEGER NOT NULL,"
                + "type TEXT NOT NULL,"
                + "class_id INTEGER REFERENCES " + T_CLASSES + "(id),"
                + "note TEXT,"
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE INDEX idx_enrollments_member ON " + T_ENROLLMENTS + "(member_id, status)");
        db.execSQL("CREATE INDEX idx_enrollments_class ON " + T_ENROLLMENTS + "(class_id, status)");
        db.execSQL("CREATE INDEX idx_classes_trainer ON " + T_CLASSES + "(trainer_id)");
        db.execSQL("CREATE INDEX idx_tx_user ON " + T_TRANSACTIONS + "(user_id)");

        seedDefaultClasses(db);
    }

    /** One class of each type so members have something to enroll in out of the box. */
    private void seedDefaultClasses(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        for (ClassType type : ClassType.values()) {
            ContentValues cv = new ContentValues();
            cv.put("name", type.specialty);
            cv.put("class_type", type.name());
            cv.put("description", type.defaultDescription);
            cv.put("status", ClassStatus.NOT_STARTED.name());
            cv.put("created_at", now);
            db.insertOrThrow(T_CLASSES, null, cv);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + T_TRANSACTIONS);
        db.execSQL("DROP TABLE IF EXISTS " + T_ATTENDANCE);
        db.execSQL("DROP TABLE IF EXISTS " + T_ENROLLMENTS);
        db.execSQL("DROP TABLE IF EXISTS " + T_CLASSES);
        db.execSQL("DROP TABLE IF EXISTS " + T_USERS);
        onCreate(db);
    }
}
