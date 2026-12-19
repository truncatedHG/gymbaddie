package com.example.stmartincare;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.stmartincare.data.PasswordHasher;
import com.example.stmartincare.data.Validator;
import com.example.stmartincare.model.AppointmentStatus;
import com.example.stmartincare.model.QueuePriority;
import com.example.stmartincare.service.BookingAssistant;
import com.example.stmartincare.service.ScheduleValidator;

import org.junit.Test;

import java.util.List;

/** Pure JVM unit tests for St. Martin Care business rules, assistant, and schedule validation. */
public class HospitalRulesTest {

    @Test
    public void bookingAssistantDetectsEmergenciesAndRedirectsToEr() {
        BookingAssistant.AssistantResponse resp =
                BookingAssistant.screenInput("Pregnant patient with heavy bleeding and severe pain");
        assertTrue(resp.isEmergency);
        assertEquals("Emergency Room (ER)", resp.suggestedService);
        assertFalse(resp.matchedEmergencyKeywords.isEmpty());
        assertTrue(resp.message.contains("Emergency Room"));
        assertTrue(resp.disclaimer.contains("does not provide medical advice"));
    }

    @Test
    public void bookingAssistantSuggestsServiceForRoutineVisit() {
        BookingAssistant.AssistantResponse resp =
                BookingAssistant.screenInput("Need prenatal checkup for pregnancy");
        assertFalse(resp.isEmergency);
        assertEquals("Obstetrics & Gynecology (OB-GYN)", resp.suggestedService);

        BookingAssistant.AssistantResponse pedia =
                BookingAssistant.screenInput("Child vaccination booster shot");
        assertFalse(pedia.isEmergency);
        assertEquals("Pediatric Immunization", pedia.suggestedService);
    }

    @Test
    public void bookingAssistantReturnsCompleteGuide() {
        List<BookingAssistant.GuideStep> steps = BookingAssistant.getStepByStepGuide();
        assertEquals(6, steps.size());
        assertTrue(steps.get(0).title.toLowerCase().contains("emergency"));
    }

    @Test
    public void scheduleValidatorEnforcesOpdHoursAndOverlaps() {
        assertTrue(ScheduleValidator.isWithinOpdHours("06:00", "17:00"));
        assertTrue(ScheduleValidator.isWithinOpdHours("08:00", "12:00"));
        assertFalse(ScheduleValidator.isWithinOpdHours("05:30", "09:00"));
        assertFalse(ScheduleValidator.isWithinOpdHours("13:00", "17:30"));
        assertFalse(ScheduleValidator.isWithinOpdHours("12:00", "10:00"));

        assertTrue(ScheduleValidator.timesOverlap("08:00", "12:00", "11:00", "14:00"));
        assertFalse(ScheduleValidator.timesOverlap("08:00", "12:00", "12:00", "15:00"));

        // 2026-12-21 is a Monday (day 1)
        assertEquals(1, ScheduleValidator.dayOfWeekFromDate("2026-12-21"));
        assertNotNull(ScheduleValidator.validateCapacity(20, 20));
        assertNull(ScheduleValidator.validateCapacity(19, 20));
    }

    @Test
    public void validatorsCheckCoreInputs() {
        assertNull(Validator.fullName("Maria Santos"));
        assertNotNull(Validator.fullName(" "));
        assertNull(Validator.phone("0917-123-4567"));
        assertNotNull(Validator.phone("123"));
        assertNull(Validator.appointmentDate("2026-12-21"));
        assertNotNull(Validator.appointmentDate("12/21/2026"));
        assertNull(Validator.time24h("08:30"));
        assertNotNull(Validator.time24h("25:00"));
        assertNull(Validator.doctorDailyLimit(15));
        assertNotNull(Validator.doctorDailyLimit(0));
    }

    @Test
    public void passwordHasherUsesSaltedSha256() {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("secret123", salt);
        assertTrue(PasswordHasher.matches("secret123", salt, hash));
        assertFalse(PasswordHasher.matches("wrong", salt, hash));
    }

    @Test
    public void queuePriorityRanksCorrectly() {
        assertTrue(QueuePriority.EMERGENCY.rank > QueuePriority.PWD.rank);
        assertTrue(QueuePriority.PWD.rank > QueuePriority.SENIOR_CITIZEN.rank);
        assertTrue(QueuePriority.SENIOR_CITIZEN.rank > QueuePriority.REGULAR.rank);
        assertTrue(AppointmentStatus.PENDING.occupiesSlot());
        assertFalse(AppointmentStatus.CANCELLED.occupiesSlot());
        assertFalse(AppointmentStatus.NO_SHOW.occupiesSlot());
    }
}
