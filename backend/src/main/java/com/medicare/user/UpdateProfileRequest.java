package com.medicare.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "{validation.required}")
        @Size(min = 2, max = 150, message = "{validation.size}")
        String fullName,

        @Size(max = 40, message = "{validation.size}")
        String phone,

        @Pattern(regexp = "^(en|ar)$", message = "{validation.size}")
        String preferredLanguage
) {}
