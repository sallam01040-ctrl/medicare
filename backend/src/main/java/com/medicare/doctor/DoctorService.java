package com.medicare.doctor;

import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.common.storage.PhotoStorageService;
import com.medicare.common.web.PageResponse;
import com.medicare.review.ReviewRepository;
import com.medicare.user.User;
import com.medicare.user.UserRepository;
import com.medicare.user.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorTimeOffRepository timeOffRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final DoctorAvailabilityService availabilityService;
    private final PhotoStorageService photoStorageService;
    private final Clock clock;

    public DoctorService(DoctorRepository doctorRepository,
                         DoctorScheduleRepository scheduleRepository,
                         DoctorTimeOffRepository timeOffRepository,
                         UserRepository userRepository,
                         ReviewRepository reviewRepository,
                         DoctorAvailabilityService availabilityService,
                         PhotoStorageService photoStorageService,
                         Clock clock) {
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.timeOffRepository = timeOffRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.availabilityService = availabilityService;
        this.photoStorageService = photoStorageService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<DoctorDtos.DoctorSummaryDto> searchPublicDoctors(
            String query,
            UUID specialtyId,
            LocalDate availableDate,
            Double minRating,
            BigDecimal maxFee,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        String q = query != null ? query.trim() : null;

        if (availableDate == null && minRating == null && maxFee == null) {
            Page<Doctor> doctorPage = doctorRepository.searchApprovedDoctors(q, specialtyId, PageRequest.of(safePage, safeSize));
            Map<UUID, RatingSummary> ratings = fetchRatingSummaries(
                    doctorPage.getContent().stream().map(Doctor::getUserId).toList());
            return PageResponse.from(doctorPage.map(d -> {
                RatingSummary rs = ratings.getOrDefault(d.getUserId(), RatingSummary.EMPTY);
                return DoctorDtos.DoctorSummaryDto.from(d, rs.average(), rs.count());
            }));
        }

        List<Doctor> candidates;
        if (availableDate != null) {
            candidates = doctorRepository.findApprovedDoctorsWithScheduleOnDay(
                    q, specialtyId, availableDate.getDayOfWeek().getValue());
        } else {
            candidates = doctorRepository.searchApprovedDoctors(q, specialtyId, PageRequest.of(0, 500)).getContent();
        }

        Map<UUID, RatingSummary> ratings = fetchRatingSummaries(
                candidates.stream().map(Doctor::getUserId).toList());

        List<DoctorDtos.DoctorSummaryDto> filtered = new ArrayList<>();
        for (Doctor doc : candidates) {
            if (maxFee != null && doc.getConsultationFee().compareTo(maxFee) > 0) {
                continue;
            }
            RatingSummary rs = ratings.getOrDefault(doc.getUserId(), RatingSummary.EMPTY);
            if (minRating != null && rs.average() < minRating) {
                continue;
            }
            if (availableDate != null && !availabilityService.hasAvailableSlotOnDate(doc, availableDate)) {
                continue;
            }
            filtered.add(DoctorDtos.DoctorSummaryDto.from(doc, rs.average(), rs.count()));
        }

        int total = filtered.size();
        int fromIdx = Math.min(safePage * safeSize, total);
        int toIdx = Math.min(fromIdx + safeSize, total);
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);

        return new PageResponse<>(
                filtered.subList(fromIdx, toIdx),
                safePage,
                safeSize,
                total,
                totalPages
        );
    }

    @Transactional(readOnly = true)
    public DoctorDtos.PublicDoctorDetailDto getPublicDoctor(UUID doctorId) {
        Doctor doc = findApprovedPublicDoctorOrThrow(doctorId);
        RatingSummary rs = fetchSingleRatingSummary(doctorId);
        List<DoctorDtos.DoctorScheduleDto> schedules = scheduleRepository
                .findAllByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId)
                .stream()
                .map(DoctorDtos.DoctorScheduleDto::from)
                .toList();

        return new DoctorDtos.PublicDoctorDetailDto(
                doc.getUserId(),
                doc.getUser().getFullName(),
                doc.getBio(),
                doc.getClinicName(),
                doc.getClinicAddress(),
                doc.getSpecialty().getId(),
                doc.getSpecialty().getNameEn(),
                doc.getSpecialty().getNameAr(),
                doc.getYearsOfExperience(),
                doc.getConsultationFee(),
                doc.getTimeZone(),
                doc.getSlotDurationMinutes(),
                doc.getUser().getPhotoPath() != null,
                rs.average(),
                rs.count(),
                schedules
        );
    }

    @Transactional(readOnly = true)
    public DoctorDtos.DoctorSlotsResponse getPublicDoctorSlots(UUID doctorId, LocalDate from, LocalDate to) {
        Doctor doc = findApprovedPublicDoctorOrThrow(doctorId);
        List<DoctorDtos.AvailableSlotDto> slots = availabilityService.getAvailableSlots(doc, from, to);
        return new DoctorDtos.DoctorSlotsResponse(doc.getUserId(), doc.getTimeZone(), doc.getSlotDurationMinutes(), slots);
    }

    @Transactional(readOnly = true)
    public PhotoStorageService.StoredPhoto loadPublicDoctorPhoto(UUID doctorId) {
        Doctor doc = findApprovedPublicDoctorOrThrow(doctorId);
        if (doc.getUser().getPhotoPath() == null) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        return photoStorageService.load(doc.getUser().getPhotoPath());
    }

    @Transactional(readOnly = true)
    public DoctorDtos.MyDoctorProfileDto getMyProfile(UUID doctorId) {
        Doctor doc = doctorRepository.findWithUserAndSpecialtyById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        RatingSummary rs = fetchSingleRatingSummary(doctorId);
        return toMyProfileDto(doc, rs);
    }

    @Transactional
    public DoctorDtos.MyDoctorProfileDto updateMyProfile(UUID doctorId, DoctorDtos.UpdateDoctorProfileRequest req) {
        Doctor doc = doctorRepository.findWithUserAndSpecialtyById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        String validZone = validateZone(req.timeZone());

        Instant now = clock.instant();
        User user = doc.getUser();
        user.setFullName(req.fullName());
        user.setPhone(req.phone());
        if (req.preferredLanguage() != null) {
            user.setPreferredLanguage(req.preferredLanguage());
        }
        user.touch(now);
        userRepository.save(user);

        doc.setBio(req.bio());
        doc.setYearsOfExperience(req.yearsOfExperience());
        doc.setConsultationFee(req.consultationFee());
        doc.setClinicName(req.clinicName());
        doc.setClinicAddress(req.clinicAddress());
        doc.setTimeZone(validZone);
        doc.setSlotDurationMinutes(req.slotDurationMinutes());
        doc.touch(now);
        doctorRepository.save(doc);

        return toMyProfileDto(doc, fetchSingleRatingSummary(doctorId));
    }

    @Transactional(readOnly = true)
    public List<DoctorDtos.DoctorScheduleDto> getMySchedules(UUID doctorId) {
        requireDoctorExists(doctorId);
        return scheduleRepository.findAllByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId).stream()
                .map(DoctorDtos.DoctorScheduleDto::from)
                .toList();
    }

    @Transactional
    public List<DoctorDtos.DoctorScheduleDto> replaceMySchedules(UUID doctorId,
                                                                 DoctorDtos.UpdateDoctorSchedulesRequest req) {
        Doctor doc = requireApprovedDoctor(doctorId);
        List<DoctorDtos.DoctorScheduleBlockRequest> blocks = req.schedules();

        Map<Integer, List<DoctorDtos.DoctorScheduleBlockRequest>> byDay = new HashMap<>();
        for (DoctorDtos.DoctorScheduleBlockRequest block : blocks) {
            if (!block.endTime().isAfter(block.startTime())) {
                throw new ApiException(ErrorCode.VALIDATION_ERROR,
                        List.of(new ApiException.FieldErrorDetail("schedules", "endTime must be after startTime")));
            }
            byDay.computeIfAbsent(block.dayOfWeek(), k -> new ArrayList<>()).add(block);
        }

        for (List<DoctorDtos.DoctorScheduleBlockRequest> dayList : byDay.values()) {
            dayList.sort(Comparator.comparing(DoctorDtos.DoctorScheduleBlockRequest::startTime));
            for (int i = 1; i < dayList.size(); i++) {
                DoctorDtos.DoctorScheduleBlockRequest prev = dayList.get(i - 1);
                DoctorDtos.DoctorScheduleBlockRequest curr = dayList.get(i);
                if (prev.endTime().isAfter(curr.startTime())) {
                    throw new ApiException(ErrorCode.SCHEDULE_OVERLAP);
                }
            }
        }

        scheduleRepository.deleteAllByDoctorId(doc.getUserId());
        scheduleRepository.flush();

        Instant now = clock.instant();
        List<DoctorSchedule> entities = blocks.stream()
                .map(b -> new DoctorSchedule(doc.getUserId(), b.dayOfWeek(), b.startTime(), b.endTime(), now))
                .toList();
        scheduleRepository.saveAll(entities);

        return scheduleRepository.findAllByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doc.getUserId()).stream()
                .map(DoctorDtos.DoctorScheduleDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DoctorDtos.DoctorTimeOffDto> getMyTimeOff(UUID doctorId) {
        requireDoctorExists(doctorId);
        return timeOffRepository.findAllByDoctorIdOrderByStartAtAsc(doctorId).stream()
                .map(DoctorDtos.DoctorTimeOffDto::from)
                .toList();
    }

    @Transactional
    public DoctorDtos.DoctorTimeOffDto createMyTimeOff(UUID doctorId, DoctorDtos.CreateTimeOffRequest req) {
        Doctor doc = requireApprovedDoctor(doctorId);
        if (!req.endAt().isAfter(req.startAt())) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    List.of(new ApiException.FieldErrorDetail("endAt", "endAt must be after startAt")));
        }
        DoctorTimeOff entity = new DoctorTimeOff(doc.getUserId(), req.startAt(), req.endAt(), req.reason(), clock.instant());
        return DoctorDtos.DoctorTimeOffDto.from(timeOffRepository.save(entity));
    }

    @Transactional
    public void deleteMyTimeOff(UUID doctorId, UUID timeOffId) {
        requireApprovedDoctor(doctorId);
        DoctorTimeOff timeOff = timeOffRepository.findByIdAndDoctorId(timeOffId, doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        timeOffRepository.delete(timeOff);
    }

    public Map<UUID, RatingSummary> fetchRatingSummaries(List<UUID> doctorIds) {
        if (doctorIds == null || doctorIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, RatingSummary> map = new HashMap<>();
        for (Object[] row : reviewRepository.getDoctorRatingSummaries(doctorIds)) {
            UUID id = (UUID) row[0];
            double avg = row[1] != null ? roundTwoDecimals(((Number) row[1]).doubleValue()) : 0.0;
            long count = row[2] != null ? ((Number) row[2]).longValue() : 0L;
            map.put(id, new RatingSummary(avg, count));
        }
        return map;
    }

    public RatingSummary fetchSingleRatingSummary(UUID doctorId) {
        Object[] row = reviewRepository.getDoctorRatingSummary(doctorId);
        if (row == null || row.length < 2) {
            return RatingSummary.EMPTY;
        }
        // Hibernate may wrap single-row aggregate as Object[1] containing Object[2] depending on query shape
        Object[] values = (row.length == 1 && row[0] instanceof Object[] nested) ? nested : row;
        double avg = values[0] != null ? roundTwoDecimals(((Number) values[0]).doubleValue()) : 0.0;
        long count = values[1] != null ? ((Number) values[1]).longValue() : 0L;
        return new RatingSummary(avg, count);
    }

    private Doctor findApprovedPublicDoctorOrThrow(UUID doctorId) {
        Doctor doc = doctorRepository.findWithUserAndSpecialtyById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (doc.getApprovalStatus() != ApprovalStatus.APPROVED
                || doc.getUser().getStatus() != UserStatus.ACTIVE
                || !doc.getSpecialty().isActive()) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
        return doc;
    }

    private Doctor requireApprovedDoctor(UUID doctorId) {
        Doctor doc = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        if (doc.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new ApiException(ErrorCode.DOCTOR_NOT_APPROVED);
        }
        return doc;
    }

    private void requireDoctorExists(UUID doctorId) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }
    }

    private String validateZone(String rawZone) {
        try {
            return ZoneId.of(rawZone.trim()).getId();
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    List.of(new ApiException.FieldErrorDetail("timeZone", "Invalid IANA time zone")));
        }
    }

    private DoctorDtos.MyDoctorProfileDto toMyProfileDto(Doctor doc, RatingSummary rs) {
        User u = doc.getUser();
        return new DoctorDtos.MyDoctorProfileDto(
                doc.getUserId(),
                u.getEmail(),
                u.getFullName(),
                u.getPhone(),
                u.getPreferredLanguage(),
                doc.getLicenseNumber(),
                doc.getBio(),
                doc.getClinicName(),
                doc.getClinicAddress(),
                doc.getSpecialty().getId(),
                doc.getSpecialty().getNameEn(),
                doc.getSpecialty().getNameAr(),
                doc.getYearsOfExperience(),
                doc.getConsultationFee(),
                doc.getApprovalStatus(),
                doc.getRejectionReason(),
                doc.getTimeZone(),
                doc.getSlotDurationMinutes(),
                u.getPhotoPath() != null,
                rs.average(),
                rs.count(),
                doc.getCreatedAt()
        );
    }

    private static double roundTwoDecimals(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    public record RatingSummary(double average, long count) {
        public static final RatingSummary EMPTY = new RatingSummary(0.0, 0L);
    }
}
