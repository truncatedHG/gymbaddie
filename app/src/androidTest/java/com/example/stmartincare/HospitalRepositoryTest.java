package com.example.stmartincare;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.stmartincare.data.DBHelper;
import com.example.stmartincare.data.HospitalRepository;
import com.example.stmartincare.model.Appointment;
import com.example.stmartincare.model.AppointmentReport;
import com.example.stmartincare.model.AppointmentStatus;
import com.example.stmartincare.model.Doctor;
import com.example.stmartincare.model.DoctorSchedule;
import com.example.stmartincare.model.OutpatientService;
import com.example.stmartincare.model.PatientNotification;
import com.example.stmartincare.model.QueueEntry;
import com.example.stmartincare.model.QueuePriority;
import com.example.stmartincare.model.Result;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/** Instrumented tests verifying all four backend modules on an in-memory SQLite database. */
@RunWith(AndroidJUnit4.class)
public class HospitalRepositoryTest {

    private DBHelper dbHelper;
    private HospitalRepository repo;

    @Before
    public void setUp() {
        Context ctx = ApplicationProvider.getApplicationContext();
        dbHelper = new DBHelper(ctx, null); // in-memory DB
        repo = new HospitalRepository(dbHelper);
    }

    @After
    public void tearDown() {
        dbHelper.close();
    }

    @Test
    public void seedsServicesDoctorsAndSchedules() {
        List<OutpatientService> services = repo.getActiveServices();
        assertEquals(12, services.size());
        assertFalse(repo.getActiveDoctors().isEmpty());
        assertFalse(repo.getAllSchedules().isEmpty());
    }

    @Test
    public void patientRequestAssignsQueueAndTracksStatus() {
        Doctor doc = repo.getActiveDoctors().get(0);
        DoctorSchedule sched = repo.getSchedulesForDoctor(doc.id).get(0);
        // 2026-12-21 is a Monday (day 1)
        Result<HospitalRepository.SubmissionResult> sub = repo.submitAppointmentRequest(
                null, "Juan Dela Cruz", "09171234567", "juan@example.com",
                sched.serviceId, doc.id, sched.id,
                "2026-12-21", "08:30", "Routine prenatal checkup", false, false);
        assertTrue(sub.isOk());
        assertNotNull(sub.value.appointment);
        Appointment appt = sub.value.appointment;
        assertEquals(AppointmentStatus.PENDING, appt.status);
        assertTrue(appt.queueNumber.startsWith("Q-20261221-"));

        Appointment tracked = repo.trackAppointmentByQueueNumber(appt.queueNumber);
        assertNotNull(tracked);
        assertEquals(appt.id, tracked.id);
    }

    @Test
    public void emergencySubmissionRedirectsToErWithoutQueuingOpd() {
        Doctor doc = repo.getActiveDoctors().get(0);
        DoctorSchedule sched = repo.getSchedulesForDoctor(doc.id).get(0);
        Result<HospitalRepository.SubmissionResult> sub = repo.submitAppointmentRequest(
                null, "Maria Emergency", "09179998888", null,
                sched.serviceId, doc.id, sched.id,
                "2026-12-21", "08:30", "Heavy bleeding and severe pain", false, false);
        assertTrue(sub.isOk());
        assertNull(sub.value.appointment);
        assertTrue(sub.value.assistantResponse.isEmergency);
    }

    @Test
    public void staffScheduleChangeNotifiesAffectedPatientsAndVoidNoShowWorks() {
        Doctor doc = repo.getActiveDoctors().get(0);
        DoctorSchedule sched = repo.getSchedulesForDoctor(doc.id).get(0);
        Result<HospitalRepository.SubmissionResult> sub = repo.submitAppointmentRequest(
                null, "Rosa Patient", "09173334444", null,
                sched.serviceId, doc.id, sched.id,
                "2026-12-21", "08:30", "Checkup", false, false);
        Appointment appt = sub.value.appointment;

        Result<Integer> updated = repo.updateScheduleAndNotify(
                sched.id, sched.dayOfWeek, "09:00", "13:00",
                sched.byAppointment, sched.room, true, "Doctor attending morning rounds");
        assertTrue(updated.isOk());
        assertEquals(Integer.valueOf(1), updated.value);

        List<PatientNotification> notifs = repo.getNotificationsForPatient(appt.patientId);
        assertTrue(notifs.stream().anyMatch(n ->
                PatientNotification.TYPE_SCHEDULE_CHANGE.equals(n.type)));

        assertTrue(repo.voidNoShow(appt.id, "Did not arrive").isOk());
        assertEquals(AppointmentStatus.NO_SHOW, repo.getAppointmentById(appt.id).status);
    }

    @Test
    public void adminPriorityOrderingAndEmergencyTransferAndReports() {
        Doctor doc = repo.getActiveDoctors().get(0);
        DoctorSchedule sched = repo.getSchedulesForDoctor(doc.id).get(0);

        Appointment regular = repo.submitAppointmentRequest(
                null, "Regular Patient", "09170001111", null,
                sched.serviceId, doc.id, sched.id,
                "2026-12-21", "08:30", "Follow up", false, false).value.appointment;

        Appointment senior = repo.submitAppointmentRequest(
                null, "Senior Patient", "09170002222", null,
                sched.serviceId, doc.id, sched.id,
                "2026-12-21", "09:00", "Consultation", false, true).value.appointment;

        List<QueueEntry> queue = repo.getQueueForDate("2026-12-21");
        assertEquals(2, queue.size());
        assertEquals(senior.id, queue.get(0).appointmentId);

        assertTrue(repo.setQueuePriority(regular.id, QueuePriority.PWD, "Verified PWD ID").isOk());
        queue = repo.getQueueForDate("2026-12-21");
        assertEquals(regular.id, queue.get(0).appointmentId);

        assertTrue(repo.transferToEmergencyRoom(senior.id, "Sudden distress").isOk());
        assertEquals(AppointmentStatus.ER_TRANSFER, repo.getAppointmentById(senior.id).status);

        AppointmentReport report = repo.getAppointmentReport("2026-12-01", "2026-12-31");
        assertEquals(2, report.totalAppointments);
        assertEquals(1, report.pwdCount);
        assertEquals(1, report.erTransferredCount);
        assertEquals(1, report.activeQueueCount);
    }

    @Test
    public void doctorCanUpdateDailyCapacity() {
        Doctor doc = repo.getActiveDoctors().get(0);
        assertTrue(repo.updateDoctorDailyLimit(doc.id, 10).isOk());
        assertEquals(10, repo.getDoctorById(doc.id).dailyPatientLimit);
        assertEquals(10, repo.getRemainingCapacityForDoctor(doc.id, "2026-12-21"));
        assertFalse(repo.updateDoctorDailyLimit(doc.id, 0).isOk());
    }
}
