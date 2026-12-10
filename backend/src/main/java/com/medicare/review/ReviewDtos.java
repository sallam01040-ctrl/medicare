package com.medicare.review;

import com.medicare.common.web.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ReviewDtos {

    private ReviewDtos() {}

    public record CreateReviewRequest(
            @Min(value = 1, message = "{validation.rating}")
            @Max(value = 5, message = "{validation.rating}")
            int rating,

            @Size(max = 1000, message = "{validation.size}")
            String comment
    ) {}

    public record ReviewDto(
            UUID id,
            UUID appointmentId,
            UUID doctorId,
            String patientDisplayName,
            int rating,
            String comment,
            Instant createdAt
    ) {}

    public record DoctorReviewsResponse(
            double averageRating,
            long totalReviews,
            PageResponse<ReviewDto> reviews
    ) {}
}
