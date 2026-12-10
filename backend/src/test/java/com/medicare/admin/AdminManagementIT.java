package com.medicare.admin;

import com.medicare.AbstractIntegrationTest;
import com.medicare.appointment.AppointmentDtos;
import com.medicare.auth.AuthDtos;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.specialty.Specialty;
import com.medicare.user.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdminManagementIT extends AbstractIntegrationTest {

    @Autowired
    private AdminService adminService;

    @Test
    void adminDashboardUserGuardsDoctorUpdatesGlobalCancelAndOpenApi() throws Exception {
        User admin = seedAdmin("root.admin@medicare.test", "AdminPass123", "Root Admin");
        AuthDtos.AuthResponse adminAuth = login("root.admin@medicare.test", "AdminPass123");
        Specialty spec1 = seedSpecialty("Cardiology", "القلب");
        Specialty spec2 = seedSpecialty("Neurology", "الأعصاب");

        // Cannot deactivate self -> 409 CANNOT_DEACTIVATE_SELF
        mockMvc.perform(post("/api/v1/admin/users/" + admin.getId() + "/deactivate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANNOT_DEACTIVATE_SELF"));

        // Create second admin -> then second admin can deactivate first, OR guard prevents deactivating last admin
        String secondAdminJson = mockMvc.perform(post("/api/v1/admin/users/admins")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AdminDtos.CreateAdminRequest("sec.admin@medicare.test", "AdminPass123",
                                        "Second Admin", null, "en"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID secondAdminId = UUID.fromString(objectMapper.readTree(secondAdminJson).get("id").asString());

        // Deactivate second admin succeeds, now only 1 active admin remains
        mockMvc.perform(post("/api/v1/admin/users/" + secondAdminId + "/deactivate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        // Re-activate second admin, then login as second admin and deactivate root admin
        mockMvc.perform(post("/api/v1/admin/users/" + secondAdminId + "/activate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        AuthDtos.AuthResponse secAuth = login("sec.admin@medicare.test", "AdminPass123");
        mockMvc.perform(post("/api/v1/admin/users/" + admin.getId() + "/deactivate")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        // Now only secAdmin is ACTIVE; attempting to deactivate the last active admin fails with CANNOT_DEACTIVATE_LAST_ADMIN
        ApiException lastAdminEx = assertThrows(ApiException.class,
                () -> adminService.deactivateUser(admin.getId(), secondAdminId));
        assertEquals(ErrorCode.CANNOT_DEACTIVATE_LAST_ADMIN, lastAdminEx.getErrorCode());

        // Register two doctors -> reject one, approve & update one
        AuthDtos.AuthResponse docRej = registerDoctor("doc.rej@medicare.test", "Pass1234", "Dr. Reject",
                spec1.getId(), "LIC-ADM-1");
        AuthDtos.AuthResponse docOk = registerDoctor("doc.ok@medicare.test", "Pass1234", "Dr. Approve",
                spec1.getId(), "LIC-ADM-2");

        mockMvc.perform(post("/api/v1/admin/doctors/" + docRej.user().id() + "/reject")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AdminDtos.RejectDoctorRequest("License document unreadable"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("REJECTED"));

        mockMvc.perform(post("/api/v1/admin/doctors/" + docOk.user().id() + "/approve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

        mockMvc.perform(put("/api/v1/admin/doctors/" + docOk.user().id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdminDtos.AdminUpdateDoctorRequest(
                                spec2.getId(), "LIC-ADM-2-UPD", "Updated bio", 12,
                                new BigDecimal("850.00"), "Updated Clinic", "Zamalek", "Africa/Cairo", 30))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialtyNameEn").value("Neurology"))
                .andExpect(jsonPath("$.consultationFee").value(850.00));

        // Book an appointment and cancel it via admin endpoint
        seedAllDayDoctorSchedule(docOk.user().id());
        AuthDtos.AuthResponse pat = registerPatient("pat.adm@medicare.test", "Pass1234", "Patient Adm");
        ZoneId cairo = ZoneId.of("Africa/Cairo");
        Instant slot = ZonedDateTime.of(LocalDate.now(cairo).plusDays(3), LocalTime.of(10, 0), cairo).toInstant();

        String bookJson = mockMvc.perform(post("/api/v1/appointments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + pat.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AppointmentDtos.BookAppointmentRequest(
                                docOk.user().id(), slot, "Headache", null, null, null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID apptId = UUID.fromString(objectMapper.readTree(bookJson).get("id").asString());

        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(3)));

        mockMvc.perform(get("/api/v1/admin/doctors")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));

        mockMvc.perform(get("/api/v1/admin/appointments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(post("/api/v1/admin/appointments/" + apptId + "/cancel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AppointmentDtos.CancelAppointmentRequest("Clinic holiday"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledBy").value("ADMIN"));

        // Dashboard & Audit Logs & OpenAPI docs verification
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDoctors").value(2))
                .andExpect(jsonPath("$.approvedDoctors").value(1))
                .andExpect(jsonPath("$.rejectedDoctors").value(1))
                .andExpect(jsonPath("$.totalAppointments").value(1))
                .andExpect(jsonPath("$.appointmentsByStatus.CANCELLED").value(1));

        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + secAuth.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(5)));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/appointments']").exists());
    }
}
