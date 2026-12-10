package com.medicare.user;

import com.medicare.doctor.ApprovalStatus;

import java.time.Instant;
import java.util.UUID;

public record UserDto(
        UUID id,
        String email,
        Role role,
        UserStatus status,
        String fullName,
        String phone,
        String preferredLanguage,
        boolean hasPhoto,
        ApprovalStatus doctorApprovalStatus,
        String doctorRejectionReason,
        Instant createdAt
) {}
