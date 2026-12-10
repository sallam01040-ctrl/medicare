package com.medicare.review;

import com.medicare.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Tag(name = "Reviews", description = "Patient appointment ratings and public doctor reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/api/v1/appointments/{appointmentId}/review")
    @PreAuthorize("hasRole('PATIENT')")
    @Operation(summary = "Submit a rating and review for a completed appointment (Patient)")
    public ResponseEntity<ReviewDtos.ReviewDto> submitReview(
            @PathVariable UUID appointmentId,
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ReviewDtos.CreateReviewRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.submitReview(appointmentId, user.getUserId(), request));
    }

    @GetMapping("/api/v1/doctors/{doctorId}/reviews")
    @Operation(summary = "List public reviews and rating summary for an approved doctor")
    public ReviewDtos.DoctorReviewsResponse listDoctorReviews(
            @PathVariable UUID doctorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return reviewService.listDoctorReviews(doctorId, page, size);
    }
}
