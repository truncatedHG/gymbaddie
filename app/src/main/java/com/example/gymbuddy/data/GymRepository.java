package com.example.gymbuddy.data;

import static com.example.gymbuddy.data.DBHelper.T_ATTENDANCE;
import static com.example.gymbuddy.data.DBHelper.T_CLASSES;
import static com.example.gymbuddy.data.DBHelper.T_ENROLLMENTS;
import static com.example.gymbuddy.data.DBHelper.T_TRANSACTIONS;
import static com.example.gymbuddy.data.DBHelper.T_USERS;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;

import com.example.gymbuddy.model.AttendanceRecord;
import com.example.gymbuddy.model.ClassMember;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.ClassType;
import com.example.gymbuddy.model.DashboardStats;
import com.example.gymbuddy.model.Enrollment;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.GymRules;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;
import com.example.gymbuddy.model.User;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * All GymBuddy business logic on top of SQLite. Every multi-step change (point deductions,
 * credits, enrollment rows, ledger rows) runs inside a single transaction so balances can
 * never drift out of sync.
 */
public class GymRepository {

    private static volatile GymRepository instance;

    private final DBHelper helper;

    public static GymRepository get(Context context) {
        if (instance == null) {
            synchronized (GymRepository.class) {
                if (instance == null) {
                    instance = new GymRepository(new DBHelper(context.getApplicationContext()));
                }
            }
        }
        return instance;
    }

    /** Visible for tests (e.g. with an in-memory {@link DBHelper}). */
    public GymRepository(DBHelper helper) {
        this.helper = helper;
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    // ------------------------------------------------------------------------------------
    // Authentication & accounts
    // ------------------------------------------------------------------------------------

    public static final class LoginResult {
        public final Role role;
        /** 0 for the admin, who is not stored in the database. */
        public final long userId;

        LoginResult(Role role, long userId) {
            this.role = role;
            this.userId = userId;
        }
    }

    public Result<LoginResult> login(String username, String password) {
        if (Validator.isBlank(username) || password == null || password.isEmpty()) {
            return Result.fail("Enter your username and password.");
        }
        String name = username.trim();
        if (GymRules.ADMIN_USERNAME.equals(name) && GymRules.ADMIN_PASSWORD.equals(password)) {
            return Result.ok(new LoginResult(Role.ADMIN, 0));
        }
        try (Cursor c = db().rawQuery(
                "SELECT id, role, password_hash, password_salt, active FROM " + T_USERS
                        + " WHERE username = ?", new String[]{name})) {
            if (!c.moveToFirst() || !PasswordHasher.matches(password, c.getString(3), c.getString(2))) {
                return Result.fail("Invalid username or password.");
            }
            if (c.getInt(4) == 0) {
                return Result.fail("This account has been deactivated.");
            }
            return Result.ok(new LoginResult(Role.valueOf(c.getString(1)), c.getLong(0)));
        }
    }

    public boolean isUsernameTaken(String username) {
        String name = username.trim();
        if (GymRules.ADMIN_USERNAME.equalsIgnoreCase(name)) return true;
        return DatabaseUtils.longForQuery(db(),
                "SELECT COUNT(*) FROM " + T_USERS + " WHERE username = ?", new String[]{name}) > 0;
    }

    /** Self-registration for members. New members start with 6,000 credit points. */
    public Result<Long> registerMember(String fullName, String username, String password,
                                       String phone, String ageText, String gender, String photoPath) {
        String error = firstError(
                Validator.fullName(fullName),
                Validator.username(username),
                Validator.password(password),
                Validator.phone(phone),
                Validator.age(ageText));
        if (error != null) return Result.fail(error);
        if (isUsernameTaken(username)) return Result.fail("Username is already taken.");

        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            ContentValues cv = baseAccount(Role.MEMBER, fullName, username, password, photoPath);
            cv.put("phone", Validator.normalizePhone(phone));
            cv.put("age", Integer.parseInt(ageText.trim()));
            cv.put("gender", Validator.isBlank(gender) ? null : gender.trim());
            cv.put("points", GymRules.MEMBER_STARTING_POINTS);
            long id = db.insertOrThrow(T_USERS, null, cv);
            logTransaction(db, id, GymRules.MEMBER_STARTING_POINTS, DBHelper.TX_SIGNUP_BONUS, null,
                    "Welcome credit points");
            db.setTransactionSuccessful();
            return Result.ok(id);
        } catch (SQLiteConstraintException e) {
            return Result.fail("Username is already taken.");
        } finally {
            db.endTransaction();
        }
    }

    /** Admin-only. Trainers start at 0 points and are immediately given any unassigned classes. */
    public Result<Long> createTrainer(String fullName, String username, String password,
                                      ClassType specialty, String photoPath) {
        String error = firstError(
                Validator.fullName(fullName),
                Validator.username(username),
                Validator.password(password),
                specialty == null ? "Select a specialty." : null);
        if (error != null) return Result.fail(error);
        if (isUsernameTaken(username)) return Result.fail("Username is already taken.");

        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            ContentValues cv = baseAccount(Role.TRAINER, fullName, username, password, photoPath);
            cv.put("specialty", specialty.name());
            cv.put("points", GymRules.TRAINER_STARTING_POINTS);
            long id = db.insertOrThrow(T_USERS, null, cv);
            assignUnassignedClasses(db, specialty);
            db.setTransactionSuccessful();
            return Result.ok(id);
        } catch (SQLiteConstraintException e) {
            return Result.fail("Username is already taken.");
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Deactivating a trainer blocks their login and hands their running classes to another
     * active trainer with the same specialty (or leaves them unassigned if none exists).
     */
    public Result<Void> setTrainerActive(long trainerId, boolean active) {
        User trainer = getUser(trainerId);
        if (trainer == null || trainer.role != Role.TRAINER) return Result.fail("Trainer not found.");
        if (trainer.active == active) return Result.ok(null);

        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("active", active ? 1 : 0);
            db.update(T_USERS, cv, "id = ?", args(trainerId));

            if (active) {
                assignUnassignedClasses(db, trainer.specialty);
            } else {
                try (Cursor c = db.rawQuery("SELECT id FROM " + T_CLASSES
                        + " WHERE trainer_id = ? AND status IN (?, ?)", new String[]{
                        String.valueOf(trainerId), ClassStatus.NOT_STARTED.name(), ClassStatus.STARTED.name()})) {
                    while (c.moveToNext()) {
                        Long replacement = findTrainerFor(db, trainer.specialty);
                        ContentValues update = new ContentValues();
                        if (replacement == null) update.putNull("trainer_id");
                        else update.put("trainer_id", replacement);
                        db.update(T_CLASSES, update, "id = ?", args(c.getLong(0)));
                    }
                }
            }
            db.setTransactionSuccessful();
            return Result.ok(null);
        } finally {
            db.endTransaction();
        }
    }

    public User getUser(long id) {
        try (Cursor c = db().rawQuery("SELECT " + USER_COLUMNS + " FROM " + T_USERS + " WHERE id = ?", args(id))) {
            return c.moveToFirst() ? readUser(c) : null;
        }
    }

    public List<User> getTrainers() {
        List<User> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT " + USER_COLUMNS + " FROM " + T_USERS
                + " WHERE role = 'TRAINER' ORDER BY active DESC, full_name", null)) {
            while (c.moveToNext()) list.add(readUser(c));
        }
        return list;
    }

    // ------------------------------------------------------------------------------------
    // Classes (admin)
    // ------------------------------------------------------------------------------------

    public Result<Long> addClass(String name, ClassType type, String description) {
        String error = firstError(Validator.className(name), type == null ? "Select a class type." : null);
        if (error != null) return Result.fail(error);

        SQLiteDatabase db = db();
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("class_type", type.name());
        cv.put("description", Validator.isBlank(description) ? type.defaultDescription : description.trim());
        cv.put("status", ClassStatus.NOT_STARTED.name());
        cv.put("created_at", System.currentTimeMillis());
        Long trainer = findTrainerFor(db, type);
        if (trainer != null) cv.put("trainer_id", trainer);
        return Result.ok(db.insertOrThrow(T_CLASSES, null, cv));
    }

    public Result<Void> updateClass(long classId, String name, ClassType type, String description) {
        String error = firstError(Validator.className(name), type == null ? "Select a class type." : null);
        if (error != null) return Result.fail(error);
        GymClass existing = getClass(classId);
        if (existing == null) return Result.fail("Class not found.");
        if (existing.status == ClassStatus.CANCELLED || existing.status == ClassStatus.COMPLETED) {
            return Result.fail("Completed or cancelled classes can't be edited.");
        }

        SQLiteDatabase db = db();
        boolean typeChanged = existing.type != type;
        if (typeChanged && countEnrollments(db, classId, null) > 0) {
            return Result.fail("The class type can't be changed after members have enrolled.");
        }
        ContentValues cv = new ContentValues();
        cv.put("name", name.trim());
        cv.put("class_type", type.name());
        cv.put("description", Validator.isBlank(description) ? type.defaultDescription : description.trim());
        if (typeChanged) {
            Long trainer = findTrainerFor(db, type);
            if (trainer == null) cv.putNull("trainer_id");
            else cv.put("trainer_id", trainer);
        }
        db.update(T_CLASSES, cv, "id = ?", args(classId));
        return Result.ok(null);
    }

    /** Cancels a class and refunds the enrollment fee to every active member. */
    public Result<Void> cancelClass(long classId) {
        GymClass gymClass = getClass(classId);
        if (gymClass == null) return Result.fail("Class not found.");
        if (gymClass.status == ClassStatus.COMPLETED) return Result.fail("A completed class can't be cancelled.");
        if (gymClass.status == ClassStatus.CANCELLED) return Result.fail("This class is already cancelled.");

        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            try (Cursor c = db.rawQuery("SELECT id, member_id, points_paid FROM " + T_ENROLLMENTS
                    + " WHERE class_id = ? AND status = 'ACTIVE'", args(classId))) {
                while (c.moveToNext()) {
                    long memberId = c.getLong(1);
                    int refund = c.getInt(2);
                    db.execSQL("UPDATE " + T_USERS + " SET points = points + ? WHERE id = ?",
                            new Object[]{refund, memberId});
                    logTransaction(db, memberId, refund, DBHelper.TX_REFUND, classId,
                            "Refund: " + gymClass.name + " was cancelled");
                }
            }
            ContentValues enrollmentUpdate = new ContentValues();
            enrollmentUpdate.put("status", Enrollment.Status.CANCELLED.name());
            db.update(T_ENROLLMENTS, enrollmentUpdate, "class_id = ? AND status = 'ACTIVE'", args(classId));

            ContentValues classUpdate = new ContentValues();
            classUpdate.put("status", ClassStatus.CANCELLED.name());
            db.update(T_CLASSES, classUpdate, "id = ?", args(classId));
            db.setTransactionSuccessful();
            return Result.ok(null);
        } finally {
            db.endTransaction();
        }
    }

    public List<GymClass> getAllClasses() {
        return queryClasses("", null, "c.id");
    }

    /** Classes a member could enroll in (not cancelled or completed). */
    public List<GymClass> getAvailableClasses() {
        return queryClasses("WHERE c.status IN ('NOT_STARTED','STARTED')", null, "c.class_type, c.id");
    }

    public List<GymClass> getTrainerClasses(long trainerId) {
        return queryClasses("WHERE c.trainer_id = ?", args(trainerId),
                "CASE c.status WHEN 'STARTED' THEN 0 WHEN 'NOT_STARTED' THEN 1 ELSE 2 END, c.id");
    }

    public GymClass getClass(long classId) {
        List<GymClass> list = queryClasses("WHERE c.id = ?", args(classId), "c.id");
        return list.isEmpty() ? null : list.get(0);
    }

    // ------------------------------------------------------------------------------------
    // Enrollment (member)
    // ------------------------------------------------------------------------------------

    /**
     * Enrolls a member and deducts the class's fixed cost. Enforces: enough points, no
     * active enrollment in the same class type, a trainer must be assigned, and sessions
     * must not have begun yet.
     *
     * @return the member's new balance
     */
    public Result<Integer> enroll(long memberId, long classId) {
        User member = getUser(memberId);
        if (member == null || member.role != Role.MEMBER) return Result.fail("Member not found.");
        GymClass gymClass = getClass(classId);
        if (gymClass == null) return Result.fail("Class not found.");
        if (gymClass.status == ClassStatus.CANCELLED) return Result.fail("This class has been cancelled.");
        if (gymClass.status == ClassStatus.COMPLETED) return Result.fail("This class is already completed.");
        if (gymClass.sessionsCompleted > 0) return Result.fail("This class has already begun its sessions.");
        if (gymClass.trainerId == null) return Result.fail("No trainer is available for this class yet.");

        SQLiteDatabase db = db();
        long activeSameType = DatabaseUtils.longForQuery(db,
                "SELECT COUNT(*) FROM " + T_ENROLLMENTS + " e JOIN " + T_CLASSES + " c ON c.id = e.class_id"
                        + " WHERE e.member_id = ? AND e.status = 'ACTIVE' AND c.class_type = ?",
                new String[]{String.valueOf(memberId), gymClass.type.name()});
        if (activeSameType > 0) {
            return Result.fail("You are already enrolled in an active " + gymClass.type.displayName
                    + " class. Complete it before enrolling again.");
        }

        int cost = gymClass.cost();
        if (member.points < cost) return Result.fail("Not enough credit points.");

        db.beginTransaction();
        try {
            if (!deductPoints(db, memberId, cost)) {
                return Result.fail("Not enough credit points.");
            }
            ContentValues cv = new ContentValues();
            cv.put("member_id", memberId);
            cv.put("class_id", classId);
            cv.put("status", Enrollment.Status.ACTIVE.name());
            cv.put("points_paid", cost);
            cv.put("sessions_attended", 0);
            cv.put("enrolled_at", System.currentTimeMillis());
            db.insertOrThrow(T_ENROLLMENTS, null, cv);
            logTransaction(db, memberId, -cost, DBHelper.TX_ENROLLMENT_FEE, classId,
                    "Enrolled in " + gymClass.name);
            refreshClassStatus(db, classId);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return Result.ok(member.points - cost);
    }

    public List<Enrollment> getMemberEnrollments(long memberId) {
        List<Enrollment> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT e.id, e.class_id, c.name, c.class_type, t.full_name,"
                + " e.status, e.points_paid, e.sessions_attended, c.sessions_completed, c.status, e.enrolled_at"
                + " FROM " + T_ENROLLMENTS + " e"
                + " JOIN " + T_CLASSES + " c ON c.id = e.class_id"
                + " LEFT JOIN " + T_USERS + " t ON t.id = c.trainer_id"
                + " WHERE e.member_id = ?"
                + " ORDER BY CASE e.status WHEN 'ACTIVE' THEN 0 ELSE 1 END, e.enrolled_at DESC", args(memberId))) {
            while (c.moveToNext()) {
                list.add(new Enrollment(c.getLong(0), c.getLong(1), c.getString(2),
                        ClassType.valueOf(c.getString(3)), c.isNull(4) ? null : c.getString(4),
                        Enrollment.Status.valueOf(c.getString(5)), c.getInt(6), c.getInt(7), c.getInt(8),
                        ClassStatus.valueOf(c.getString(9)), c.getLong(10)));
            }
        }
        return list;
    }

    public List<AttendanceRecord> getAttendance(long enrollmentId) {
        List<AttendanceRecord> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT session_number, present, marked_at FROM " + T_ATTENDANCE
                + " WHERE enrollment_id = ? ORDER BY session_number", args(enrollmentId))) {
            while (c.moveToNext()) {
                list.add(new AttendanceRecord(c.getInt(0), c.getInt(1) == 1, c.getLong(2)));
            }
        }
        return list;
    }

    // ------------------------------------------------------------------------------------
    // Sessions & attendance (trainer)
    // ------------------------------------------------------------------------------------

    /** Members with an active or completed enrollment in the class. */
    public List<ClassMember> getClassMembers(long classId) {
        List<ClassMember> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT e.id, u.id, u.full_name, u.points, e.sessions_attended, e.status"
                + " FROM " + T_ENROLLMENTS + " e JOIN " + T_USERS + " u ON u.id = e.member_id"
                + " WHERE e.class_id = ? AND e.status IN ('ACTIVE','COMPLETED')"
                + " ORDER BY u.full_name", args(classId))) {
            while (c.moveToNext()) {
                list.add(new ClassMember(c.getLong(0), c.getLong(1), c.getString(2), c.getInt(3),
                        c.getInt(4), Enrollment.Status.valueOf(c.getString(5))));
            }
        }
        return list;
    }

    /**
     * Records the next session of a class. Every active member is marked: those in
     * {@code presentEnrollmentIds} are Present (member −10 points, trainer +10 points);
     * everyone else is Absent (no charge). After the 6th session the class and all its
     * enrollments become Completed.
     *
     * @return the session number that was recorded
     */
    public Result<Integer> recordSession(long trainerId, long classId, Set<Long> presentEnrollmentIds) {
        GymClass gymClass = getClass(classId);
        if (gymClass == null) return Result.fail("Class not found.");
        if (gymClass.trainerId == null || gymClass.trainerId != trainerId) {
            return Result.fail("You are not the trainer assigned to this class.");
        }
        switch (gymClass.status) {
            case NOT_STARTED:
                return Result.fail("At least " + GymRules.MIN_MEMBERS_TO_START
                        + " members must be enrolled before sessions can run.");
            case COMPLETED:
                return Result.fail("All " + GymRules.SESSIONS_PER_CLASS + " sessions are already finished.");
            case CANCELLED:
                return Result.fail("This class has been cancelled.");
            default:
                break;
        }

        List<ClassMember> active = new ArrayList<>();
        Set<Long> activeIds = new HashSet<>();
        for (ClassMember m : getClassMembers(classId)) {
            if (m.status == Enrollment.Status.ACTIVE) {
                active.add(m);
                activeIds.add(m.enrollmentId);
            }
        }
        if (!activeIds.containsAll(presentEnrollmentIds)) {
            return Result.fail("Attendance includes a member who isn't enrolled in this class.");
        }
        for (ClassMember m : active) {
            if (presentEnrollmentIds.contains(m.enrollmentId) && m.points < GymRules.POINTS_PER_SESSION) {
                return Result.fail(m.fullName + " doesn't have enough credit points for this session.");
            }
        }

        int sessionNumber = gymClass.sessionsCompleted + 1;
        int fee = GymRules.POINTS_PER_SESSION;
        long now = System.currentTimeMillis();
        String note = gymClass.name + " — session " + sessionNumber;

        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            int presentCount = 0;
            for (ClassMember m : active) {
                boolean present = presentEnrollmentIds.contains(m.enrollmentId);
                ContentValues att = new ContentValues();
                att.put("enrollment_id", m.enrollmentId);
                att.put("session_number", sessionNumber);
                att.put("present", present ? 1 : 0);
                att.put("marked_by", trainerId);
                att.put("marked_at", now);
                db.insertOrThrow(T_ATTENDANCE, null, att);

                if (present) {
                    if (!deductPoints(db, m.memberId, fee)) {
                        return Result.fail(m.fullName + " doesn't have enough credit points for this session.");
                    }
                    db.execSQL("UPDATE " + T_ENROLLMENTS + " SET sessions_attended = sessions_attended + 1"
                            + " WHERE id = ?", new Object[]{m.enrollmentId});
                    logTransaction(db, m.memberId, -fee, DBHelper.TX_SESSION_FEE, classId, note);
                    presentCount++;
                }
            }

            int earned = presentCount * fee;
            if (earned > 0) {
                db.execSQL("UPDATE " + T_USERS + " SET points = points + ? WHERE id = ?",
                        new Object[]{earned, trainerId});
                logTransaction(db, trainerId, earned, DBHelper.TX_SESSION_EARNING, classId,
                        note + " (" + presentCount + " present)");
            }

            db.execSQL("UPDATE " + T_CLASSES + " SET sessions_completed = ? WHERE id = ?",
                    new Object[]{sessionNumber, classId});
            if (sessionNumber >= GymRules.SESSIONS_PER_CLASS) {
                ContentValues done = new ContentValues();
                done.put("status", Enrollment.Status.COMPLETED.name());
                db.update(T_ENROLLMENTS, done, "class_id = ? AND status = 'ACTIVE'", args(classId));
            }
            refreshClassStatus(db, classId);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return Result.ok(sessionNumber);
    }

    // ------------------------------------------------------------------------------------
    // Admin dashboard
    // ------------------------------------------------------------------------------------

    public DashboardStats getDashboardStats() {
        SQLiteDatabase db = db();
        int members = (int) DatabaseUtils.longForQuery(db,
                "SELECT COUNT(*) FROM " + T_USERS + " WHERE role = 'MEMBER'", null);
        int trainers = (int) DatabaseUtils.longForQuery(db,
                "SELECT COUNT(*) FROM " + T_USERS + " WHERE role = 'TRAINER' AND active = 1", null);
        Map<ClassType, Integer> perType = new EnumMap<>(ClassType.class);
        for (ClassType type : ClassType.values()) perType.put(type, 0);
        try (Cursor c = db.rawQuery("SELECT c.class_type, COUNT(DISTINCT e.member_id) FROM " + T_ENROLLMENTS
                + " e JOIN " + T_CLASSES + " c ON c.id = e.class_id WHERE e.status = 'ACTIVE'"
                + " GROUP BY c.class_type", null)) {
            while (c.moveToNext()) perType.put(ClassType.valueOf(c.getString(0)), c.getInt(1));
        }
        return new DashboardStats(members, trainers, perType);
    }

    // ------------------------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------------------------

    private static final String USER_COLUMNS =
            "id, role, full_name, username, phone, age, gender, photo_path, specialty, points, active";

    private static User readUser(Cursor c) {
        return new User(c.getLong(0), Role.valueOf(c.getString(1)), c.getString(2), c.getString(3),
                c.getString(4), c.isNull(5) ? null : c.getInt(5), c.getString(6), c.getString(7),
                ClassType.fromDbValue(c.getString(8)), c.getInt(9), c.getInt(10) == 1);
    }

    private List<GymClass> queryClasses(String where, String[] args, String orderBy) {
        List<GymClass> list = new ArrayList<>();
        try (Cursor c = db().rawQuery("SELECT c.id, c.name, c.class_type, c.description, c.trainer_id,"
                + " t.full_name, c.sessions_completed, c.status,"
                + " (SELECT COUNT(*) FROM " + T_ENROLLMENTS + " e WHERE e.class_id = c.id"
                + "   AND e.status IN ('ACTIVE','COMPLETED'))"
                + " FROM " + T_CLASSES + " c LEFT JOIN " + T_USERS + " t ON t.id = c.trainer_id "
                + where + " ORDER BY " + orderBy, args)) {
            while (c.moveToNext()) {
                list.add(new GymClass(c.getLong(0), c.getString(1), ClassType.valueOf(c.getString(2)),
                        c.getString(3), c.isNull(4) ? null : c.getLong(4), c.getString(5), c.getInt(6),
                        ClassStatus.valueOf(c.getString(7)), c.getInt(8)));
            }
        }
        return list;
    }

    private ContentValues baseAccount(Role role, String fullName, String username, String password,
                                      String photoPath) {
        String salt = PasswordHasher.newSalt();
        ContentValues cv = new ContentValues();
        cv.put("role", role.name());
        cv.put("full_name", fullName.trim());
        cv.put("username", username.trim());
        cv.put("password_salt", salt);
        cv.put("password_hash", PasswordHasher.hash(password, salt));
        cv.put("photo_path", photoPath);
        cv.put("active", 1);
        cv.put("created_at", System.currentTimeMillis());
        return cv;
    }

    /**
     * Deducts points only if the balance covers it. Must be called inside a transaction
     * ({@code beginTransaction()} holds an exclusive lock, so check-then-update is safe).
     */
    private static boolean deductPoints(SQLiteDatabase db, long userId, int amount) {
        long balance = DatabaseUtils.longForQuery(db,
                "SELECT points FROM " + T_USERS + " WHERE id = ?", args(userId));
        if (balance < amount) return false;
        db.execSQL("UPDATE " + T_USERS + " SET points = points - ? WHERE id = ?", new Object[]{amount, userId});
        return true;
    }

    private static void logTransaction(SQLiteDatabase db, long userId, int amount, String type,
                                       Long classId, String note) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("amount", amount);
        cv.put("type", type);
        if (classId != null) cv.put("class_id", classId);
        cv.put("note", note);
        cv.put("created_at", System.currentTimeMillis());
        db.insertOrThrow(T_TRANSACTIONS, null, cv);
    }

    /** Active trainer with the matching specialty and the lightest current class load. */
    private static Long findTrainerFor(SQLiteDatabase db, ClassType type) {
        try (Cursor c = db.rawQuery("SELECT u.id FROM " + T_USERS + " u"
                + " WHERE u.role = 'TRAINER' AND u.active = 1 AND u.specialty = ?"
                + " ORDER BY (SELECT COUNT(*) FROM " + T_CLASSES + " c WHERE c.trainer_id = u.id"
                + "   AND c.status IN ('NOT_STARTED','STARTED')), u.id LIMIT 1", new String[]{type.name()})) {
            return c.moveToFirst() ? c.getLong(0) : null;
        }
    }

    private static void assignUnassignedClasses(SQLiteDatabase db, ClassType type) {
        try (Cursor c = db.rawQuery("SELECT id FROM " + T_CLASSES + " WHERE trainer_id IS NULL"
                + " AND class_type = ? AND status IN ('NOT_STARTED','STARTED')", new String[]{type.name()})) {
            while (c.moveToNext()) {
                Long trainer = findTrainerFor(db, type);
                if (trainer == null) return;
                ContentValues cv = new ContentValues();
                cv.put("trainer_id", trainer);
                db.update(T_CLASSES, cv, "id = ?", args(c.getLong(0)));
            }
        }
    }

    private static void refreshClassStatus(SQLiteDatabase db, long classId) {
        try (Cursor c = db.rawQuery("SELECT status, sessions_completed FROM " + T_CLASSES + " WHERE id = ?",
                args(classId))) {
            if (!c.moveToFirst()) return;
            boolean cancelled = ClassStatus.CANCELLED.name().equals(c.getString(0));
            int sessions = c.getInt(1);
            int active = (int) countEnrollments(db, classId, Enrollment.Status.ACTIVE);
            ClassStatus status = ClassStatus.derive(cancelled, sessions, active);
            ContentValues cv = new ContentValues();
            cv.put("status", status.name());
            db.update(T_CLASSES, cv, "id = ?", args(classId));
        }
    }

    private static long countEnrollments(SQLiteDatabase db, long classId, Enrollment.Status status) {
        if (status == null) {
            return DatabaseUtils.longForQuery(db,
                    "SELECT COUNT(*) FROM " + T_ENROLLMENTS + " WHERE class_id = ?", args(classId));
        }
        return DatabaseUtils.longForQuery(db,
                "SELECT COUNT(*) FROM " + T_ENROLLMENTS + " WHERE class_id = ? AND status = ?",
                new String[]{String.valueOf(classId), status.name()});
    }

    private static String[] args(long id) {
        return new String[]{String.valueOf(id)};
    }

    private static String firstError(String... errors) {
        for (String e : errors) if (e != null) return e;
        return null;
    }
}
