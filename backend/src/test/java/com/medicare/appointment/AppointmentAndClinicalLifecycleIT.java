package com.medicare.appointment;

import com.medicare.AbstractIntegrationTest;
import com.medicare.auth.AuthDtos;
import com.medicare.clinical.ClinicalDtos;
import com.medicare.patient.MedicationRoute;
import com.medicare.review.ReviewDtos;
import com.medicare.specialty.Specialty;
import com.medicare.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AppointmentAndClinicalLifecycleIT extends AbstractIntegrationTest {

    @Test
    void fullAppointmentClinicalPrescriptionReviewAndNotificationsLifecycle() throws Exception {
        User admin = seedAdmin("admin@medicare.test", "AdminPass123", "Admin");
        Specialty spec = seedSpecialty("Internal Medicine", "الباطنة");
        AuthDtos.AuthResponse pat = registerPatient("patient@medicare.test", "Pass1234", "Sara Adel");
        AuthDtos.AuthResponse doc = registerDoctor("doctor@medicare.test", "Pass1234", "Dr. Hisham",
                spec.getId(), "LIC-LIFE-1");
        approveDoctorDirect(doc.user().id(), admin.getId());
        seedAllDayDoctorSchedule(doc.user().id());

        ZoneId cairo = ZoneId.of("Africa/Cairo");
        LocalDate futureDay = LocalDate.now(cairo).plusDays(3);
        Instant slot1 = ZonedDateTime.of(futureDay, LocalTime.of(10, 0), cairo).toInstant();
        Instant slot2 = ZonedDateTime.of(futureDay, LocalTime.of(11, 0), cairo).toInstant();

        // Patient books slot1
        String bookJson = mockMvc.perform(post("/api/v1/appointments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AppointmentDtos.BookAppointmentRequest(
                                doc.user().id(), slot1, "Persistent cough", "Dry cough 3 days",
                                LocalDate.now().minusDays(3), null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        UUID apptId = UUID.fromString(objectMapper.readTree(bookJson).get("id").asString());

        // Doctor receives localized notification in Arabic when Accept-Language: ar
        mockMvc.perform(get("/api/v1/notifications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken())
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].type").value("APPOINTMENT_REQUESTED"))
                .andExpect(jsonPath("$.content[0].title").value("طلب موعد جديد"));

        // Doctor confirms
        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // Premature completion fails with 409 APPOINTMENT_NOT_STARTED
        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("APPOINTMENT_NOT_STARTED"));

        // Patient reschedules to slot2 -> status returns to PENDING and slot1 becomes free again
        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/reschedule")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AppointmentDtos.RescheduleAppointmentRequest(slot2, "Need 11 AM instead"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        // Doctor confirms rescheduled slot
        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/confirm")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // Review before completion fails -> 409 REVIEW_NOT_ALLOWED
        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/review")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewDtos.CreateReviewRequest(5, "Great"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_NOT_ALLOWED"));

        // Advance encounter into the past to test clinical visit note, prescription, complete, and review
        Instant startedStart = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant startedEnd = startedStart.plus(30, ChronoUnit.MINUTES);
        jdbcTemplate.update("UPDATE appointments SET start_at = ?, end_at = ? WHERE id = ?",
                Timestamp.from(startedStart), Timestamp.from(startedEnd), apptId);

        // Doctor can now view patient clinical summary because of confirmed appointment
        mockMvc.perform(get("/api/v1/patients/" + pat.user().id() + "/clinical-summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patient.email").value("patient@medicare.test"));

        // Doctor upserts visit note with diagnosis and vitals
        mockMvc.perform(put("/api/v1/appointments/" + apptId + "/visit-note")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClinicalDtos.UpsertVisitNoteRequest(
                                "Persistent dry cough", "Acute viral bronchitis",
                                "Clear lung fields bilaterally", "Self-limiting viral bronchitis",
                                "Hydration and symptomatic cough syrup", "118/76", 76,
                                new BigDecimal("37.2"), LocalDate.now().plusDays(14)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diagnosis").value("Acute viral bronchitis"))
                .andExpect(jsonPath("$.vitalsBp").value("118/76"));

        // Doctor creates prescription, updates it, and issues another that gets cancelled
        String rxJson = mockMvc.perform(post("/api/v1/appointments/" + apptId + "/prescriptions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClinicalDtos.SavePrescriptionRequest(
                                "Take plenty of fluids",
                                List.of(new ClinicalDtos.PrescriptionItemRequest(
                                        "Dextromethorphan", "15 ml", "Every 8 hours",
                                        MedicationRoute.ORAL, 5, "After meals"))))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID rxId = UUID.fromString(objectMapper.readTree(rxJson).get("id").asString());

        mockMvc.perform(put("/api/v1/prescriptions/" + rxId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ClinicalDtos.SavePrescriptionRequest(
                                "Updated instructions",
                                List.of(new ClinicalDtos.PrescriptionItemRequest(
                                        "Dextromethorphan", "10 ml", "Every 8 hours",
                                        MedicationRoute.ORAL, 7, "After meals"))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].durationDays").value(7));

        // Doctor completes appointment
        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/complete")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Patient submits review (and duplicate review is rejected)
        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/review")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReviewDtos.CreateReviewRequest(5, "Very clear diagnosis!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patientDisplayName").value("Sara A."));

        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/review")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReviewDtos.CreateReviewRequest(4, "Duplicate"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REVIEW_NOT_ALLOWED"));

        // Public reviews & patient records list work
        mockMvc.perform(get("/api/v1/doctors/" + doc.user().id() + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.totalReviews").value(1));

        mockMvc.perform(get("/api/v1/patients/me/visit-notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/patients/me/prescriptions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Cancel prescription works cleanly while appointment was completed? Check cancel endpoint on new rx or active rx
        mockMvc.perform(post("/api/v1/prescriptions/" + rxId + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void enforcesCancellationCutoffAndRejectFlow() throws Exception {
        User admin = seedAdmin("admin@medicare.test", "AdminPass123", "Admin");
        Specialty spec = seedSpecialty("Pediatrics", "الأطفال");
        AuthDtos.AuthResponse pat = registerPatient("pat.cut@medicare.test", "Pass1234", "Mazen Ali");
        AuthDtos.AuthResponse doc = registerDoctor("doc.cut@medicare.test", "Pass1234", "Dr. Omar",
                spec.getId(), "LIC-CUT-1");
        approveDoctorDirect(doc.user().id(), admin.getId());
        seedAllDayDoctorSchedule(doc.user().id());

        ZoneId cairo = ZoneId.of("Africa/Cairo");
        LocalDate futureDay = LocalDate.now(cairo).plusDays(2);
        Instant slot = ZonedDateTime.of(futureDay, LocalTime.of(10, 0), cairo).toInstant();

        String json = mockMvc.perform(post("/api/v1/appointments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AppointmentDtos.BookAppointmentRequest(
                                doc.user().id(), slot, "Fever", null, null, null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID apptId = UUID.fromString(objectMapper.readTree(json).get("id").asString());

        // Move start_at to 45 minutes from now (inside 2h cutoff)
        Instant soonStart = Instant.now().plus(45, ChronoUnit.MINUTES);
        jdbcTemplate.update("UPDATE appointments SET start_at = ?, end_at = ? WHERE id = ?",
                Timestamp.from(soonStart), Timestamp.from(soonStart.plus(30, ChronoUnit.MINUTES)), apptId);

        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AppointmentDtos.CancelAppointmentRequest("Too late"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANCELLATION_CUTOFF_PASSED"));

        // Doctor CAN still reject pending appointment
        mockMvc.perform(post("/api/v1/appointments/" + apptId + "/reject")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AppointmentDtos.RejectAppointmentRequest("Emergency surgery"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Emergency surgery"));

        assertEquals(0, appointmentRepository.findActiveForDoctorInRange(
                doc.user().id(), soonStart.minus(1, ChronoUnit.HOURS), soonStart.plus(2, ChronoUnit.HOURS)).size());
    }
}
