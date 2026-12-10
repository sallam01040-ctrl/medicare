package com.medicare.user;

import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(
        @NotBlank(message = "{validation.required}")
        String currentPassword,

        @NotBlank(message = "{validation.required}")
        String newPassword
) {}
