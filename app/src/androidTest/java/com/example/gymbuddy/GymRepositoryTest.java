package com.example.gymbuddy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.gymbuddy.data.DBHelper;
import com.example.gymbuddy.data.GymRepository;
import com.example.gymbuddy.model.ClassMember;
import com.example.gymbuddy.model.ClassStatus;
import com.example.gymbuddy.model.ClassType;
import com.example.gymbuddy.model.Enrollment;
import com.example.gymbuddy.model.GymClass;
import com.example.gymbuddy.model.Result;
import com.example.gymbuddy.model.Role;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashSet;
import java.util.Set;

/** Exercises the business rules against a fresh in-memory SQLite database. */
@RunWith(AndroidJUnit4.class)
public class GymRepositoryTest {

    private DBHelper helper;
    private GymRepository repo;

    @Before
    public void setUp() {
        helper = new DBHelper(InstrumentationRegistry.getInstrumentation().getTargetContext(), null);
        repo = new GymRepository(helper);
    }

    @After
    public void tearDown() {
        helper.close();
    }

    private long member(String username) {
        Result<Long> r = repo.registerMember("Member " + username, username, "secret1",
                "09171234567", "25", null, null);
        assertTrue(r.error, r.isOk());
        return r.value;
    }

    private long trainer(String username, ClassType type) {
        Result<Long> r = repo.createTrainer("Trainer " + username, username, "secret1", type, null);
        assertTrue(r.error, r.isOk());
        return r.value;
    }

    private GymClass seeded(ClassType type) {
        for (GymClass c : repo.getAllClasses()) if (c.type == type) return c;
        throw new AssertionError("no seeded class for " + type);
    }

    private Set<Long> allEnrollments(long classId) {
        Set<Long> ids = new HashSet<>();
        for (ClassMember m : repo.getClassMembers(classId)) ids.add(m.enrollmentId);
        return ids;
    }

    @Test
    public void adminLoginIsHardcoded() {
        Result<GymRepository.LoginResult> ok = repo.login("admin", "p@sword");
        assertTrue(ok.isOk());
        assertEquals(Role.ADMIN, ok.value.role);
        assertFalse(repo.login("admin", "wrong").isOk());
    }

    @Test
    public void registrationRules() {
        long id = member("juan");
        assertEquals(6000, repo.getUser(id).points);
        assertEquals("Username is already taken.",
                repo.registerMember("Dup", "JUAN", "secret1", "09171234567", "25", null, null).error);
        assertEquals("Username is already taken.",
                repo.registerMember("Adm", "admin", "secret1", "09171234567", "25", null, null).error);
        assertFalse(repo.registerMember("Kid", "kid", "secret1", "09171234567", "17", null, null).isOk());
        assertFalse(repo.registerMember("Short", "short", "12345", "09171234567", "20", null, null).isOk());
        assertEquals(Role.MEMBER, repo.login("juan", "secret1").value.role);
    }

    @Test
    public void trainerAutoAssignedBySpecialty() {
        assertNull(seeded(ClassType.YOGA).trainerId);
        long yogaTrainer = trainer("yogi", ClassType.YOGA);
        assertEquals(Long.valueOf(yogaTrainer), seeded(ClassType.YOGA).trainerId);
        assertNull(seeded(ClassType.BOXING).trainerId);
        assertEquals(0, repo.getUser(yogaTrainer).points);
    }

    @Test
    public void sampleScenarioFromSpec() {
        long trainerId = trainer("yogi", ClassType.YOGA);
        trainer("zumbi", ClassType.ZUMBA);
        trainer("boxer", ClassType.BOXING);
        long yoga = seeded(ClassType.YOGA).id;

        long a = member("anna");
        long b = member("ben");
        long c = member("cara");

        assertEquals(Integer.valueOf(3100), repo.enroll(a, yoga).value);
        assertEquals(ClassStatus.NOT_STARTED, repo.getClass(yoga).status);
        // Sessions cannot run below 3 members.
        assertFalse(repo.recordSession(trainerId, yoga, new HashSet<>()).isOk());

        // No duplicate active enrollment.
        assertFalse(repo.enroll(a, yoga).isOk());

        repo.enroll(b, yoga);
        repo.enroll(c, yoga);
        assertEquals(ClassStatus.STARTED, repo.getClass(yoga).status);

        for (int i = 1; i <= 6; i++) {
            Result<Integer> r = repo.recordSession(trainerId, yoga, allEnrollments(yoga));
            assertTrue(r.error, r.isOk());
            assertEquals(Integer.valueOf(i), r.value);
        }

        assertEquals(3040, repo.getUser(a).points);
        assertEquals(180, repo.getUser(trainerId).points);
        assertEquals(ClassStatus.COMPLETED, repo.getClass(yoga).status);
        assertEquals(Enrollment.Status.COMPLETED, repo.getMemberEnrollments(a).get(0).status);
        assertEquals(6, repo.getAttendance(repo.getMemberEnrollments(a).get(0).id).size());
        assertFalse(repo.recordSession(trainerId, yoga, new HashSet<>()).isOk());

        // 3,040 points: can afford Zumba (2,500) but not Boxing (4,500).
        assertEquals("Not enough credit points.", repo.enroll(a, seeded(ClassType.BOXING).id).error);
        assertEquals(Integer.valueOf(540), repo.enroll(a, seeded(ClassType.ZUMBA).id).value);

        // After completing Yoga, the member may enroll in a new Yoga class again.
        long yoga2 = repo.addClass("Morning Yoga", ClassType.YOGA, null).value;
        assertEquals("Not enough credit points.", repo.enroll(a, yoga2).error);
        assertTrue(repo.enroll(b, yoga2).isOk());
    }

    @Test
    public void absentMembersAreNotCharged() {
        long trainerId = trainer("zumbi", ClassType.ZUMBA);
        long zumba = seeded(ClassType.ZUMBA).id;
        long a = member("anna");
        long b = member("ben");
        long c = member("cara");
        repo.enroll(a, zumba);
        repo.enroll(b, zumba);
        repo.enroll(c, zumba);

        Set<Long> present = new HashSet<>();
        for (ClassMember m : repo.getClassMembers(zumba)) if (m.memberId == a) present.add(m.enrollmentId);
        assertTrue(repo.recordSession(trainerId, zumba, present).isOk());

        assertEquals(3490, repo.getUser(a).points);
        assertEquals(3500, repo.getUser(b).points);
        assertEquals(10, repo.getUser(trainerId).points);
        // Another trainer cannot record this class.
        long other = trainer("other", ClassType.YOGA);
        assertFalse(repo.recordSession(other, zumba, present).isOk());
    }

    @Test
    public void cancelClassRefundsMembers() {
        trainer("boxer", ClassType.BOXING);
        long boxing = seeded(ClassType.BOXING).id;
        long a = member("anna");
        repo.enroll(a, boxing);
        assertEquals(1500, repo.getUser(a).points);
        assertTrue(repo.cancelClass(boxing).isOk());
        assertEquals(6000, repo.getUser(a).points);
        assertEquals(ClassStatus.CANCELLED, repo.getClass(boxing).status);
        assertFalse(repo.enroll(a, boxing).isOk());
    }

    @Test
    public void enrollmentRequiresTrainer() {
        long a = member("anna");
        assertEquals("No trainer is available for this class yet.",
                repo.enroll(a, seeded(ClassType.YOGA).id).error);
    }

    @Test
    public void deactivatedTrainerCannotLoginAndClassesMove() {
        long t1 = trainer("coach1", ClassType.YOGA);
        long t2 = trainer("coach2", ClassType.YOGA);
        long yoga = seeded(ClassType.YOGA).id;
        assertEquals(Long.valueOf(t1), repo.getClass(yoga).trainerId);

        assertTrue(repo.setTrainerActive(t1, false).isOk());
        assertEquals("This account has been deactivated.", repo.login("coach1", "secret1").error);
        assertEquals(Long.valueOf(t2), repo.getClass(yoga).trainerId);
    }

    @Test
    public void dashboardCounts() {
        trainer("yogi", ClassType.YOGA);
        long a = member("anna");
        member("ben");
        repo.enroll(a, seeded(ClassType.YOGA).id);
        assertEquals(2, repo.getDashboardStats().memberCount);
        assertEquals(1, repo.getDashboardStats().trainerCount);
        assertEquals(Integer.valueOf(1), repo.getDashboardStats().enrolledPerType.get(ClassType.YOGA));
        assertEquals(Integer.valueOf(0), repo.getDashboardStats().enrolledPerType.get(ClassType.BOXING));
    }
}
