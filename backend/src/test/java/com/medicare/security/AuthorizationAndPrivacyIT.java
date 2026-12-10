package com.medicare.security;

import com.medicare.AbstractIntegrationTest;
import com.medicare.auth.AuthDtos;
import com.medicare.common.audit.AuditAction;
import com.medicare.doctor.DoctorDtos;
import com.medicare.specialty.Specialty;
import com.medicare.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthorizationAndPrivacyIT extends AbstractIntegrationTest {

    @Test
    void enforcesRbacUnapprovedDoctorDeactivatedMidSessionAndArabicLocalization() throws Exception {
        User admin = seedAdmin("admin@medicare.test", "AdminPass123", "Admin");
        AuthDtos.AuthResponse adminAuth = login("admin@medicare.test", "AdminPass123");
        Specialty spec = seedSpecialty("Dermatology", "الجلدية");

        AuthDtos.AuthResponse pat1 = registerPatient("pat1@medicare.test", "Pass1234", "Patient One");
        AuthDtos.AuthResponse pat2 = registerPatient("pat2@medicare.test", "Pass1234", "Patient Two");
        AuthDtos.AuthResponse pendingDoc = registerDoctor("doc@medicare.test", "Pass1234", "Dr. Pending",
                spec.getId(), "LIC-PRIV-1");

        // Unauthenticated protected request -> 401
        mockMvc.perform(get("/api/v1/appointments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        // Patient cannot access admin or doctor endpoints -> 403
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat1.accessToken()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/v1/doctors/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat1.accessToken()))
                .andExpect(status().isForbidden());

        // Patient cannot read another patient's clinical summary -> 403
        mockMvc.perform(get("/api/v1/patients/" + pat2.user().id() + "/clinical-summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat1.accessToken()))
                .andExpect(status().isForbidden());

        // Unapproved doctor cannot manage schedules -> 403 DOCTOR_NOT_APPROVED, and Arabic localization works
        mockMvc.perform(put("/api/v1/doctors/me/schedules")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pendingDoc.accessToken())
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new DoctorDtos.UpdateDoctorSchedulesRequest(
                                        List.of(new DoctorDtos.DoctorScheduleBlockRequest(
                                                1, LocalTime.of(9, 0), LocalTime.of(12, 0)))))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("DOCTOR_NOT_APPROVED"))
                .andExpect(jsonPath("$.detail", containsString("بانتظار موافقة")));

        // Approve doctor; doctor still cannot inspect pat1's clinical summary with zero appointment relationship
        approveDoctorDirect(pendingDoc.user().id(), admin.getId());
        mockMvc.perform(get("/api/v1/patients/" + pat1.user().id() + "/clinical-summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pendingDoc.accessToken()))
                .andExpect(status().isForbidden());

        // Admin CAN inspect clinical summary and creates MEDICAL_RECORD_ACCESSED audit log
        mockMvc.perform(get("/api/v1/patients/" + pat1.user().id() + "/clinical-summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patient.email").value("pat1@medicare.test"));

        assertTrue(auditLogRepository.findAll().stream()
                .anyMatch(a -> a.getAction() == AuditAction.MEDICAL_RECORD_ACCESSED));

        // Deactivate pat1 mid-session -> active JWT rejected with 401 ACCOUNT_DISABLED
        mockMvc.perform(post("/api/v1/admin/users/" + pat1.user().id() + "/deactivate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat1.accessToken()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));

        // CORS preflight works for configured frontend origin
        mockMvc.perform(options("/api/v1/doctors")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }
}
