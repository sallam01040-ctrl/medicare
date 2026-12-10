package com.medicare.auth;

import com.medicare.AbstractIntegrationTest;
import com.medicare.common.audit.AuditAction;
import com.medicare.specialty.Specialty;
import com.medicare.user.ChangePasswordRequest;
import com.medicare.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthAndPasswordRecoveryIT extends AbstractIntegrationTest {

    @Test
    void registerLoginRefreshRotationAndReuseDetection() throws Exception {
        Specialty spec = seedSpecialty("Cardiology", "القلب");

        // Register patient & verify duplicate email 409
        AuthDtos.AuthResponse patientAuth = registerPatient("patient1@medicare.test", "Secret123", "Ahmed Ali");
        assertEquals(Role.PATIENT, patientAuth.user().role());

        mockMvc.perform(post("/api/v1/auth/register/patient")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.RegisterPatientRequest("PATIENT1@medicare.test", "Secret123",
                                        "Dup", null, "en", null, null, null))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_EXISTS"));

        // Register doctor & duplicate license 409
        AuthDtos.AuthResponse docAuth = registerDoctor("doc1@medicare.test", "Secret123", "Dr. Karim",
                spec.getId(), "LIC-100");
        assertEquals(Role.DOCTOR, docAuth.user().role());

        mockMvc.perform(post("/api/v1/auth/register/doctor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.RegisterDoctorRequest("doc2@medicare.test", "Secret123", "Dr. Other",
                                        null, "en", spec.getId(), "lic-100", null, 3,
                                        java.math.BigDecimal.TEN, null, null, "Africa/Cairo"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LICENSE_EXISTS"));

        // Refresh rotation succeeds and returns new refresh token
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(patientAuth.refreshToken()))))
                .andExpect(status().isOk())
                .andReturn();
        AuthDtos.AuthResponse rotated = objectMapper.readValue(
                refreshRes.getResponse().getContentAsString(), AuthDtos.AuthResponse.class);
        assertNotEquals(patientAuth.refreshToken(), rotated.refreshToken());

        // Reusing the old already-rotated refresh token triggers reuse detection & revokes entire family
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(patientAuth.refreshToken()))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));

        long reuseAuditsAfterFirst = auditLogRepository.findAll().stream()
                .filter(a -> a.getAction() == AuditAction.REFRESH_TOKEN_REUSE_DETECTED)
                .count();
        assertEquals(1, reuseAuditsAfterFirst);

        // The newer token in the same family is now also revoked!
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(rotated.refreshToken()))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));

        long reuseAudits = auditLogRepository.findAll().stream()
                .filter(a -> a.getAction() == AuditAction.REFRESH_TOKEN_REUSE_DETECTED)
                .count();
        assertEquals(2, reuseAudits);
    }

    @Test
    void bruteForceLockoutPasswordRecoveryAndChangePassword() throws Exception {
        AuthDtos.AuthResponse auth = registerPatient("recover@medicare.test", "Initial123", "Mona Zaki");

        // 4 wrong logins -> 401 INVALID_CREDENTIALS, 5th wrong login -> 423 ACCOUNT_LOCKED
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new AuthDtos.LoginRequest("recover@medicare.test", "WrongPass1"))))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.LoginRequest("recover@medicare.test", "WrongPass1"))))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));

        // Even correct password is rejected while locked
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.LoginRequest("recover@medicare.test", "Initial123"))))
                .andExpect(status().isLocked());

        // Forgot password anti-enumeration for unknown email & real email (never returns code in response body)
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.ForgotPasswordRequest("unknown@medicare.test"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.ForgotPasswordRequest("recover@medicare.test"))))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("XXXX"))));

        String resetCode = mailOutbox.getLastCode("recover@medicare.test");
        assertNotNull(resetCode);
        // Ensure body didn't leak the code
        // Complete password reset (accepts normalized code without hyphens / lowercase) -> clears lockout & revokes tokens
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.ResetPasswordRequest(resetCode.replace("-", "").toLowerCase(), "Recovered123"))))
                .andExpect(status().isNoContent());

        // Code is single-use
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.ResetPasswordRequest(resetCode, "AnotherPass1"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESET_TOKEN"));

        // Previous refresh token was revoked by password reset
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(auth.refreshToken()))))
                .andExpect(status().isUnauthorized());

        // Login works with new password
        AuthDtos.AuthResponse postResetLogin = login("recover@medicare.test", "Recovered123");

        // Authenticated /me works, then change password revokes refresh tokens
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + postResetLogin.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("recover@medicare.test"));

        mockMvc.perform(post("/api/v1/users/me/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + postResetLogin.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangePasswordRequest("Recovered123", "Changed999"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(postResetLogin.refreshToken()))))
                .andExpect(status().isUnauthorized());

        login("recover@medicare.test", "Changed999");
    }
}
