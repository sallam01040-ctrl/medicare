package com.medicare.doctor;

import com.medicare.appointment.Appointment;
import com.medicare.appointment.AppointmentRepository;
import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import com.medicare.config.MedicareProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DoctorAvailabilityService {

    private static final int MAX_RANGE_DAYS = 31;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorTimeOffRepository timeOffRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicareProperties properties;
    private final Clock clock;

    public DoctorAvailabilityService(DoctorScheduleRepository scheduleRepository,
                                     DoctorTimeOffRepository timeOffRepository,
                                     AppointmentRepository appointmentRepository,
                                     MedicareProperties properties,
                                     Clock clock) {
        this.scheduleRepository = scheduleRepository;
        this.timeOffRepository = timeOffRepository;
        this.appointmentRepository = appointmentRepository;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<DoctorDtos.AvailableSlotDto> getAvailableSlots(Doctor doctor, LocalDate fromDate, LocalDate toDate) {
        ZoneId zone = ZoneId.of(doctor.getTimeZone());
        Instant now = clock.instant();
        LocalDate start = fromDate != null ? fromDate : LocalDate.now(clock.withZone(zone));
        LocalDate end = toDate != null ? toDate : start.plusDays(6);

        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) > MAX_RANGE_DAYS) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    List.of(new ApiException.FieldErrorDetail("to", "Date range must be within 0 to 31 days")));
        }

        List<DoctorSchedule> schedules = scheduleRepository.findAllByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctor.getUserId());
        if (schedules.isEmpty()) {
            return List.of();
        }
        Map<Integer, List<DoctorSchedule>> byDay = schedules.stream()
                .collect(Collectors.groupingBy(DoctorSchedule::getDayOfWeek));

        Instant rangeStart = start.atStartOfDay(zone).toInstant();
        Instant rangeEnd = end.plusDays(1).atStartOfDay(zone).toInstant();

        List<DoctorTimeOff> timeOffs = timeOffRepository.findOverlapping(doctor.getUserId(), rangeStart, rangeEnd);
        List<Appointment> activeAppointments = appointmentRepository.findActiveForDoctorInRange(doctor.getUserId(), rangeStart, rangeEnd);

        Duration slotDuration = Duration.ofMinutes(doctor.getSlotDurationMinutes());
        Instant minAllowedStart = now.plus(properties.appointments().minLeadTime());
        Instant maxAllowedStart = now.plus(properties.appointments().bookingHorizon());

        List<DoctorDtos.AvailableSlotDto> slots = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            List<DoctorSchedule> dayBlocks = byDay.get(day.getDayOfWeek().getValue());
            if (dayBlocks == null || dayBlocks.isEmpty()) {
                continue;
            }
            for (DoctorSchedule block : dayBlocks) {
                LocalTime cursor = block.getStartTime();
                while (!cursor.plus(slotDuration).isAfter(block.getEndTime())) {
                    LocalTime slotEndLocal = cursor.plus(slotDuration);
                    ZonedDateTime startZdt = ZonedDateTime.of(day, cursor, zone);
                    ZonedDateTime endZdt = ZonedDateTime.of(day, slotEndLocal, zone);
                    Instant slotStart = startZdt.toInstant();
                    Instant slotEnd = endZdt.toInstant();

                    if (!slotStart.isBefore(minAllowedStart)
                            && !slotStart.isAfter(maxAllowedStart)
                            && !overlapsTimeOff(timeOffs, slotStart, slotEnd)
                            && !overlapsAppointments(activeAppointments, slotStart, slotEnd)) {
                        slots.add(new DoctorDtos.AvailableSlotDto(
                                slotStart,
                                slotEnd,
                                day.toString(),
                                TIME_FMT.format(cursor),
                                TIME_FMT.format(slotEndLocal)
                        ));
                    }
                    cursor = slotEndLocal;
                }
            }
        }
        return slots;
    }

    @Transactional(readOnly = true)
    public boolean hasAvailableSlotOnDate(Doctor doctor, LocalDate date) {
        return !getAvailableSlots(doctor, date, date).isEmpty();
    }

    @Transactional(readOnly = true)
    public boolean isSlotBookableScheduleWise(Doctor doctor, Instant startAt, Instant endAt) {
        Instant now = clock.instant();
        Instant minAllowedStart = now.plus(properties.appointments().minLeadTime());
        Instant maxAllowedStart = now.plus(properties.appointments().bookingHorizon());
        if (startAt.isBefore(minAllowedStart) || startAt.isAfter(maxAllowedStart)) {
            return false;
        }

        ZoneId zone = ZoneId.of(doctor.getTimeZone());
        ZonedDateTime startZdt = startAt.atZone(zone);
        ZonedDateTime endZdt = endAt.atZone(zone);
        if (!startZdt.toLocalDate().equals(endZdt.toLocalDate())) {
            return false;
        }
        if (Duration.between(startAt, endAt).toMinutes() != doctor.getSlotDurationMinutes()) {
            return false;
        }

        LocalTime startLocal = startZdt.toLocalTime();
        LocalTime endLocal = endZdt.toLocalTime();
        int dayOfWeek = startZdt.getDayOfWeek().getValue();
        List<DoctorSchedule> dayBlocks = scheduleRepository.findAllByDoctorIdAndDayOfWeekOrderByStartTimeAsc(
                doctor.getUserId(), dayOfWeek);

        boolean fitsBlock = dayBlocks.stream().anyMatch(block -> {
            if (startLocal.isBefore(block.getStartTime()) || endLocal.isAfter(block.getEndTime())) {
                return false;
            }
            long offsetMinutes = Duration.between(block.getStartTime(), startLocal).toMinutes();
            return offsetMinutes >= 0 && (offsetMinutes % doctor.getSlotDurationMinutes() == 0);
        });
        if (!fitsBlock) {
            return false;
        }

        return timeOffRepository.findOverlapping(doctor.getUserId(), startAt, endAt).isEmpty();
    }

    private boolean overlapsTimeOff(List<DoctorTimeOff> timeOffs, Instant start, Instant end) {
        for (DoctorTimeOff t : timeOffs) {
            if (t.getStartAt().isBefore(end) && t.getEndAt().isAfter(start)) {
                return true;
            }
        }
        return false;
    }

    private boolean overlapsAppointments(List<Appointment> appointments, Instant start, Instant end) {
        for (Appointment a : appointments) {
            if (a.getStartAt().isBefore(end) && a.getEndAt().isAfter(start)) {
                return true;
            }
        }
        return false;
    }
}
