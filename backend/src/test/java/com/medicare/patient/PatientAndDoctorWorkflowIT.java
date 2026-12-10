package com.medicare.patient;

import com.medicare.AbstractIntegrationTest;
import com.medicare.auth.AuthDtos;
import com.medicare.doctor.DoctorDtos;
import com.medicare.specialty.SpecialtyDtos;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientAndDoctorWorkflowIT extends AbstractIntegrationTest {

    @Test
    void patientHealthProfileCrudAndPhotoUpload() throws Exception {
        AuthDtos.AuthResponse pat = registerPatient("pat.health@medicare.test", "Pass1234", "Nour Hassan");
        String token = pat.accessToken();

        // Update demographics
        PatientDtos.UpdatePatientProfileRequest profileReq = new PatientDtos.UpdatePatientProfileRequest(
                "Nour Hassan Updated", "+201112223344", "ar",
                LocalDate.of(1994, 8, 12), Gender.FEMALE, BloodType.B_POS,
                new BigDecimal("165.00"), new BigDecimal("60.00"),
                "Cairo, Egypt", "Tarek Hassan", "+201112223355"
        );
        mockMvc.perform(put("/api/v1/patients/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(profileReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bloodType").value("B_POS"))
                .andExpect(jsonPath("$.preferredLanguage").value("ar"));

        // Conditions CRUD
        String condBody = mockMvc.perform(post("/api/v1/patients/me/conditions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PatientDtos.MedicalConditionRequest(
                                        "Type 2 Diabetes", "Managed with diet", LocalDate.of(2022, 1, 10),
                                        ConditionStatus.CHRONIC, "Check HbA1c quarterly"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID condId = UUID.fromString(objectMapper.readTree(condBody).get("id").asString());

        mockMvc.perform(put("/api/v1/patients/me/conditions/" + condId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PatientDtos.MedicalConditionRequest(
                                        "Type 2 Diabetes", "Well controlled", LocalDate.of(2022, 1, 10),
                                        ConditionStatus.MANAGED, "Updated"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MANAGED"));

        // Allergies CRUD
        String allergyBody = mockMvc.perform(post("/api/v1/patients/me/allergies")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PatientDtos.PatientAllergyRequest(
                                        "Sulfa", "Rash", AllergySeverity.MODERATE, null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID allergyId = UUID.fromString(objectMapper.readTree(allergyBody).get("id").asString());

        // Medications CRUD + date validation
        mockMvc.perform(post("/api/v1/patients/me/medications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PatientDtos.PatientMedicationRequest(
                                        "Metformin", "500mg", "Twice daily", MedicationRoute.ORAL,
                                        LocalDate.of(2025, 5, 10), LocalDate.of(2025, 5, 1), null, true))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        String medBody = mockMvc.perform(post("/api/v1/patients/me/medications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PatientDtos.PatientMedicationRequest(
                                        "Metformin", "500mg", "Twice daily", MedicationRoute.ORAL,
                                        LocalDate.of(2025, 1, 1), null, "With meals", true))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID medId = UUID.fromString(objectMapper.readTree(medBody).get("id").asString());

        // Clinical summary aggregates all three
        mockMvc.perform(get("/api/v1/patients/" + pat.user().id() + "/clinical-summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conditions", hasSize(1)))
                .andExpect(jsonPath("$.allergies", hasSize(1)))
                .andExpect(jsonPath("$.medications", hasSize(1)));

        // Delete items
        mockMvc.perform(delete("/api/v1/patients/me/conditions/" + condId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/patients/me/allergies/" + allergyId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/patients/me/medications/" + medId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        // Profile photo upload, fetch, and delete
        byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        MockMultipartFile photo = new MockMultipartFile("file", "me.jpg", "image/jpeg", jpegBytes);
        mockMvc.perform(multipart("/api/v1/users/me/photo")
                        .file(photo)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPhoto").value(true));

        mockMvc.perform(get("/api/v1/users/" + pat.user().id() + "/photo")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));

        mockMvc.perform(delete("/api/v1/users/me/photo")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasPhoto").value(false));
    }

    @Test
    void specialtyCrudDoctorScheduleOverlapTimeOffAndPublicSearch() throws Exception {
        seedAdmin("admin@medicare.test", "AdminPass123", "Admin");
        AuthDtos.AuthResponse adminAuth = login("admin@medicare.test", "AdminPass123");

        // Admin creates two specialties
        String cardJson = mockMvc.perform(post("/api/v1/admin/specialties")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SpecialtyDtos.SpecialtyRequest("Cardiology", "القلب", "Heart", "قلب", true))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID cardId = UUID.fromString(objectMapper.readTree(cardJson).get("id").asString());

        String unusedJson = mockMvc.perform(post("/api/v1/admin/specialties")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SpecialtyDtos.SpecialtyRequest("Temp Spec", "مؤقت", null, null, true))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID unusedId = UUID.fromString(objectMapper.readTree(unusedJson).get("id").asString());

        AuthDtos.AuthResponse doc = registerDoctor("dr.sami@medicare.test", "Pass1234", "Dr. Sami",
                cardId, "LIC-SPEC-1");

        // Cannot delete specialty assigned to a doctor -> 409 SPECIALTY_IN_USE
        mockMvc.perform(delete("/api/v1/admin/specialties/" + cardId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SPECIALTY_IN_USE"));

        // Can delete unused specialty
        mockMvc.perform(delete("/api/v1/admin/specialties/" + unusedId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken()))
                .andExpect(status().isNoContent());

        // Public search hides PENDING doctor until approved
        mockMvc.perform(get("/api/v1/doctors"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // Admin approves doctor
        mockMvc.perform(post("/api/v1/admin/doctors/" + doc.user().id() + "/approve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

        // Overlapping schedule blocks rejected with 400 SCHEDULE_OVERLAP
        LocalDate futureDay = LocalDate.now(ZoneId.of("Africa/Cairo")).plusDays(3);
        int dow = futureDay.getDayOfWeek().getValue();
        mockMvc.perform(put("/api/v1/doctors/me/schedules")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new DoctorDtos.UpdateDoctorSchedulesRequest(List.of(
                                        new DoctorDtos.DoctorScheduleBlockRequest(dow, LocalTime.of(9, 0), LocalTime.of(12, 0)),
                                        new DoctorDtos.DoctorScheduleBlockRequest(dow, LocalTime.of(11, 30), LocalTime.of(14, 0))
                                )))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SCHEDULE_OVERLAP"));

        // Valid schedule saved (09:00 - 11:00 => 4 slots of 30m)
        mockMvc.perform(put("/api/v1/doctors/me/schedules")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new DoctorDtos.UpdateDoctorSchedulesRequest(List.of(
                                        new DoctorDtos.DoctorScheduleBlockRequest(dow, LocalTime.of(9, 0), LocalTime.of(11, 0))
                                )))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Create time-off removing 09:30-10:30 (leaves 09:00 and 10:30 => 2 slots)
        ZoneId cairo = ZoneId.of("Africa/Cairo");
        Instant offStart = ZonedDateTime.of(futureDay, LocalTime.of(9, 30), cairo).toInstant();
        Instant offEnd = ZonedDateTime.of(futureDay, LocalTime.of(10, 30), cairo).toInstant();
        mockMvc.perform(post("/api/v1/doctors/me/time-off")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new DoctorDtos.CreateTimeOffRequest(offStart, offEnd, "Surgery"))))
                .andExpect(status().isCreated());

        // Public search & slots reflect availableDate and time-off removal
        mockMvc.perform(get("/api/v1/doctors")
                        .param("availableDate", futureDay.toString())
                        .param("specialtyId", cardId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        String slotsBody = mockMvc.perform(get("/api/v1/doctors/" + doc.user().id() + "/slots")
                        .param("from", futureDay.toString())
                        .param("to", futureDay.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots", hasSize(2)))
                .andReturn().getResponse().getContentAsString();
        assertTrue(slotsBody.contains("09:00"));
        assertTrue(slotsBody.contains("10:30"));
    }
}
