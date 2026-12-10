package com.medicare.review;

import com.medicare.appointment.Appointment;
import com.medicare.appointment.AppointmentRepository;
import com.medicare.appointment.AppointmentStatus;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.common.web.PageResponse;
import com.medicare.doctor.ApprovalStatus;
import com.medicare.doctor.Doctor;
import com.medicare.doctor.DoctorRepository;
import com.medicare.doctor.DoctorService;
import com.medicare.user.User;
import com.medicare.user.UserRepository;
import com.medicare.user.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final DoctorService doctorService;
    private final Clock clock;

    public ReviewService(ReviewRepository reviewRepository,
                         AppointmentRepository appointmentRepository,
                         DoctorRepository doctorRepository,
                         UserRepository userRepository,
                         DoctorService doctorService,
                         Clock clock) {
        this.reviewRepository = reviewRepository;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.doctorService = doctorService;
        this.clock = clock;
    }

    @Transactional
    public ReviewDtos.ReviewDto submitReview(UUID appointmentId, UUID patientId, ReviewDtos.CreateReviewRequest req) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (!appt.getPatientId().equals(patientId)) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        if (appt.getStatus() != AppointmentStatus.COMPLETED) {
            throw new ApiException(ErrorCode.REVIEW_NOT_ALLOWED);
        }
        if (reviewRepository.existsByAppointmentId(appointmentId)) {
            throw new ApiException(ErrorCode.REVIEW_NOT_ALLOWED);
        }

        String comment = (req.comment() != null && !req.comment().isBlank()) ? req.comment().trim() : null;
        Review review = new Review(appointmentId, appt.getDoctorId(), patientId, req.rating(), comment, clock.instant());
        review = reviewRepository.saveAndFlush(review);

        User patient = userRepository.findById(patientId).orElse(null);
        return new ReviewDtos.ReviewDto(
                review.getId(),
                review.getAppointmentId(),
                review.getDoctorId(),
                formatDisplayName(patient != null ? patient.getFullName() : null),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public ReviewDtos.DoctorReviewsResponse listDoctorReviews(UUID doctorId, int page, int size) {
        Doctor doc = doctorRepository.findWithUserAndSpecialtyById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (doc.getApprovalStatus() != ApprovalStatus.APPROVED
                || doc.getUser().getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        Page<Review> reviewPage = reviewRepository.findAllByDoctorIdOrderByCreatedAtDesc(
                doctorId, PageRequest.of(safePage, safeSize));

        Set<UUID> patientIds = new HashSet<>();
        reviewPage.getContent().forEach(r -> patientIds.add(r.getPatientId()));
        Map<UUID, User> users = new HashMap<>();
        userRepository.findAllById(patientIds).forEach(u -> users.put(u.getId(), u));

        Page<ReviewDtos.ReviewDto> dtoPage = reviewPage.map(r -> {
            User u = users.get(r.getPatientId());
            return new ReviewDtos.ReviewDto(
                    r.getId(),
                    r.getAppointmentId(),
                    r.getDoctorId(),
                    formatDisplayName(u != null ? u.getFullName() : null),
                    r.getRating(),
                    r.getComment(),
                    r.getCreatedAt()
            );
        });

        DoctorService.RatingSummary summary = doctorService.fetchSingleRatingSummary(doctorId);
        return new ReviewDtos.DoctorReviewsResponse(summary.average(), summary.count(), PageResponse.from(dtoPage));
    }

    private String formatDisplayName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "Patient";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        return parts[0] + " " + parts[parts.length - 1].charAt(0) + ".";
    }
}
