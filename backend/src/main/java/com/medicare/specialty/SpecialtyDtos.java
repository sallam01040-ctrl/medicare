package com.medicare.specialty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class SpecialtyDtos {

    private SpecialtyDtos() {}

    public record SpecialtyDto(
            UUID id,
            String nameEn,
            String nameAr,
            String descriptionEn,
            String descriptionAr,
            boolean active,
            Instant createdAt
    ) {
        public static SpecialtyDto from(Specialty s) {
            return new SpecialtyDto(
                    s.getId(),
                    s.getNameEn(),
                    s.getNameAr(),
                    s.getDescriptionEn(),
                    s.getDescriptionAr(),
                    s.isActive(),
                    s.getCreatedAt()
            );
        }
    }

    public record SpecialtyRequest(
            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 120, message = "{validation.size}")
            String nameEn,

            @NotBlank(message = "{validation.required}")
            @Size(min = 2, max = 120, message = "{validation.size}")
            String nameAr,

            @Size(max = 2000, message = "{validation.size}")
            String descriptionEn,

            @Size(max = 2000, message = "{validation.size}")
            String descriptionAr,

            Boolean active
    ) {}
}
