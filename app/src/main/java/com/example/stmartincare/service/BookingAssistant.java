package com.example.stmartincare.service;

import com.example.stmartincare.model.HospitalRules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Rule-based AI scheduling assistant for St. Martin Maternity & Pediatric Hospital.
 * Provides a step-by-step booking guide, suggests outpatient departments based on keywords,
 * and screens critical/emergency cases to direct patients immediately to the Emergency Room (ER).
 *
 * Strictly rule-based: does not give medical advice or replace healthcare professionals.
 */
public final class BookingAssistant {

    /** A single step in the patient booking guide. */
    public static final class GuideStep {
        public final int stepNumber;
        public final String title;
        public final String instruction;
        public final String tip;

        public GuideStep(int stepNumber, String title, String instruction, String tip) {
            this.stepNumber = stepNumber;
            this.title = title;
            this.instruction = instruction;
            this.tip = tip;
        }
    }

    /** Result returned by the rule-based assistant. */
    public static final class AssistantResponse {
        public final boolean isEmergency;
        public final String message;
        public final List<String> matchedEmergencyKeywords;
        public final String suggestedService;
        public final String nextStepHint;
        public final String disclaimer;

        public AssistantResponse(boolean isEmergency, String message,
                                 List<String> matchedEmergencyKeywords,
                                 String suggestedService, String nextStepHint) {
            this.isEmergency = isEmergency;
            this.message = message;
            this.matchedEmergencyKeywords = matchedEmergencyKeywords;
            this.suggestedService = suggestedService;
            this.nextStepHint = nextStepHint;
            this.disclaimer = HospitalRules.ASSISTANT_DISCLAIMER;
        }
    }

    private static final List<String> EMERGENCY_KEYWORDS = Collections.unmodifiableList(Arrays.asList(
            "emergency",
            "heavy bleeding",
            "bleeding heavily",
            "vaginal bleeding",
            "unconscious",
            "not breathing",
            "difficulty breathing",
            "shortness of breath",
            "trouble breathing",
            "choking",
            "seizure",
            "convulsion",
            "chest pain",
            "stroke",
            "fainted",
            "collapsed",
            "water broke",
            "labor pain",
            "contractions",
            "baby not moving",
            "blue lips",
            "cyanosis",
            "severe pain",
            "high fever",
            "poisoning",
            "head injury",
            "anaphylaxis",
            "severe allergy"
    ));

    private static final Map<String, List<String>> SERVICE_KEYWORDS = new LinkedHashMap<>();

    static {
        SERVICE_KEYWORDS.put("Obstetrics & Gynecology (OB-GYN)",
                Arrays.asList("prenatal", "pregnancy", "pregnant", "ob", "ob-gyn", "maternity", "postnatal", "ultrasound", "pap smear"));
        SERVICE_KEYWORDS.put("Pediatric Immunization",
                Arrays.asList("vaccine", "vaccination", "immunization", "booster", "shot"));
        SERVICE_KEYWORDS.put("Pediatrics",
                Arrays.asList("child", "baby", "infant", "toddler", "kid", "pediatric", "pedia", "newborn", "cough", "cold", "checkup"));
        SERVICE_KEYWORDS.put("Neonatology",
                Arrays.asList("neonate", "premature", "nicu", "jaundice"));
        SERVICE_KEYWORDS.put("Family Medicine",
                Arrays.asList("family", "general checkup", "physical exam", "medical certificate", "adult checkup"));
        SERVICE_KEYWORDS.put("Internal Medicine",
                Arrays.asList("hypertension", "blood pressure", "diabetes", "asthma", "internal"));
        SERVICE_KEYWORDS.put("Cardiology",
                Arrays.asList("heart", "palpitation", "cardio", "ecg"));
        SERVICE_KEYWORDS.put("Dermatology",
                Arrays.asList("skin", "rash", "eczema", "allergy", "acne"));
        SERVICE_KEYWORDS.put("ENT (Ear, Nose, Throat)",
                Arrays.asList("ear", "nose", "throat", "tonsil", "sinus", "hearing"));
        SERVICE_KEYWORDS.put("Ophthalmology",
                Arrays.asList("eye", "vision", "blurred", "glasses"));
        SERVICE_KEYWORDS.put("Dental Medicine",
                Arrays.asList("tooth", "dental", "gums", "braces", "toothache"));
        SERVICE_KEYWORDS.put("Nutrition & Dietetics",
                Arrays.asList("nutrition", "diet", "weight", "breastfeeding", "lactation"));
    }

    private BookingAssistant() {
    }

    /** Full step-by-step booking guide shown to patients. */
    public static List<GuideStep> getStepByStepGuide() {
        List<GuideStep> steps = new ArrayList<>();
        steps.add(new GuideStep(
                1,
                "Emergency Check",
                "If the patient is experiencing severe symptoms (heavy bleeding, difficulty breathing, seizures, unconsciousness, labor contractions, or baby not moving), do not book an outpatient slot. Proceed immediately to the Emergency Room (ER).",
                "For urgent life-threatening situations, go straight to the ER 24/7."));
        steps.add(new GuideStep(
                2,
                "Browse Outpatient Services",
                "Review the available outpatient specialties and select the service you need.",
                "OPD operates from 6:00 AM to 5:00 PM."));
        steps.add(new GuideStep(
                3,
                "Check Doctor Schedules",
                "Choose a doctor and check their available clinic days, hours, and remaining daily slots.",
                "Some doctors operate by appointment only."));
        steps.add(new GuideStep(
                4,
                "Enter Patient Details",
                "Provide the patient's full name, active contact number, preferred date/time, and reason for visit.",
                "Indicate if the patient is a PWD or Senior Citizen for queue priority."));
        steps.add(new GuideStep(
                5,
                "Submit & Receive Queue Number",
                "Submit your request to receive a queue number immediately.",
                "Keep your queue number to track status updates."));
        steps.add(new GuideStep(
                6,
                "Track Request Status",
                "Monitor your request status: Pending, Accepted, Declined, Rescheduled, or Cancelled.",
                "You will be notified if the doctor's schedule changes."));
        return steps;
    }

    /**
     * Screens free-text symptoms or visit reason for emergency keywords.
     * Directs critical cases to the Emergency Room (ER) immediately.
     */
    public static AssistantResponse screenInput(String reasonText) {
        String normalized = reasonText == null ? "" : reasonText.toLowerCase(Locale.ROOT).trim();
        List<String> matched = findEmergencyKeywords(normalized);
        if (!matched.isEmpty()) {
            return new AssistantResponse(
                    true,
                    HospitalRules.ER_DIRECTIVE,
                    matched,
                    "Emergency Room (ER)",
                    "Proceed directly to the Emergency Room (ER). Do not wait for an OPD queue number.");
        }

        String suggestedService = suggestServiceForReason(normalized);
        String msg;
        if (suggestedService != null) {
            msg = "No emergency keywords detected. Based on your description, you may browse schedules under "
                    + suggestedService + ".";
        } else {
            msg = "No emergency keywords detected. Please select an outpatient service and an available doctor schedule to continue.";
        }
        return new AssistantResponse(
                false,
                msg,
                Collections.emptyList(),
                suggestedService,
                "Select your preferred outpatient service, doctor, and clinic date.");
    }

    /** Pure emergency check helper. */
    public static boolean isEmergencyText(String reasonText) {
        if (reasonText == null || reasonText.trim().isEmpty()) return false;
        return !findEmergencyKeywords(reasonText.toLowerCase(Locale.ROOT)).isEmpty();
    }

    private static List<String> findEmergencyKeywords(String normalizedText) {
        List<String> hits = new ArrayList<>();
        if (normalizedText.isEmpty()) return hits;
        for (String keyword : EMERGENCY_KEYWORDS) {
            if (normalizedText.contains(keyword)) {
                hits.add(keyword);
            }
        }
        return hits;
    }

    /** Suggests an outpatient service name from keywords, or null if unclear. */
    public static String suggestServiceForReason(String reasonText) {
        if (reasonText == null || reasonText.trim().isEmpty()) return null;
        String normalized = reasonText.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, List<String>> entry : SERVICE_KEYWORDS.entrySet()) {
            for (String kw : entry.getValue()) {
                if (normalized.contains(kw)) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    /** Returns the next guided booking step based on which fields the patient has completed. */
    public static GuideStep guideNextStep(String reasonText, boolean hasServiceSelected,
                                          boolean hasDoctorSelected, boolean hasPatientDetails) {
        List<GuideStep> guide = getStepByStepGuide();
        if (isEmergencyText(reasonText)) {
            return guide.get(0); // Emergency check / ER redirect
        }
        if (!hasServiceSelected) {
            return guide.get(1);
        }
        if (!hasDoctorSelected) {
            return guide.get(2);
        }
        if (!hasPatientDetails) {
            return guide.get(3);
        }
        return guide.get(4);
    }
}
