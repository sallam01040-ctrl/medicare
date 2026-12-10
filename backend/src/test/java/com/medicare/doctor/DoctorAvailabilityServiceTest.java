package com.medicare.doctor;

import com.medicare.appointment.Appointment;
import com.medicare.appointment.AppointmentRepository;
import com.medicare.config.MedicareProperties;
import com.medicare.specialty.Specialty;
import com.medicare.user.Role;
import com.medicare.user.User;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class DoctorAvailabilityServiceTest {

    @Test
    void computesSlotsRespectingLeadTimeTimeOffAndActiveAppointments() {
        DoctorScheduleRepository scheduleRepo = Mockito.mock(DoctorScheduleRepository.class);
        DoctorTimeOffRepository timeOffRepo = Mockito.mock(DoctorTimeOffRepository.class);
        AppointmentRepository appointmentRepo = Mockito.mock(AppointmentRepository.class);

        // Fixed now: 2026-12-14 08:30 Cairo (UTC+2 -> 06:30Z). Day of week: Monday (1)
        ZoneId cairo = ZoneId.of("Africa/Cairo");
        Instant now = ZonedDateTime.of(2026, 12, 14, 8, 30, 0, 0, cairo).toInstant();
        Clock clock = Clock.fixed(now, cairo);

        MedicareProperties props = new MedicareProperties(
                null,
                new MedicareProperties.Appointments(Duration.ofHours(2), Duration.ofHours(1), Duration.ofDays(90)),
                new MedicareProperties.Clinic("Africa/Cairo"),
                null, null, null, null, null, null, null
        );

        DoctorAvailabilityService service = new DoctorAvailabilityService(
                scheduleRepo, timeOffRepo, appointmentRepo, props, clock);

        UUID doctorId = UUID.randomUUID();
        User user = new User("dr@medicare.local", "hash", Role.DOCTOR, "Dr. Test", null, "en", now);
        Specialty spec = new Specialty("Cardiology", "القلب", null, null, true, now);
        Doctor doctor = Doctor.createForUser(user, spec, "LIC-1", null, 5, BigDecimal.TEN, null, null, "Africa/Cairo", now);
        // Set private userId via reflection? Actually createForUser copies user.getId() which is null before persist;
        // let's spy or verify with null doctorId consistently across mocks
        when(scheduleRepo.findAllByDoctorIdOrderByDayOfWeekAscStartTimeAsc(any()))
                .thenReturn(List.of(new DoctorSchedule(doctorId, 1, LocalTime.of(9, 0), LocalTime.of(11, 0), now)));
        when(scheduleRepo.findAllByDoctorIdAndDayOfWeekOrderByStartTimeAsc(any(), eq(1)))
                .thenReturn(List.of(new DoctorSchedule(doctorId, 1, LocalTime.of(9, 0), LocalTime.of(11, 0), now)));

        // Time off blocks 10:00 - 10:30
        Instant offStart = ZonedDateTime.of(2026, 12, 14, 10, 0, 0, 0, cairo).toInstant();
        Instant offEnd = ZonedDateTime.of(2026, 12, 14, 10, 30, 0, 0, cairo).toInstant();
        when(timeOffRepo.findOverlapping(any(), any(), any()))
                .thenReturn(List.of(new DoctorTimeOff(doctorId, offStart, offEnd, "Meeting", now)));

        // Active appointment blocks 09:30 - 10:00
        Instant apptStart = ZonedDateTime.of(2026, 12, 14, 9, 30, 0, 0, cairo).toInstant();
        Instant apptEnd = ZonedDateTime.of(2026, 12, 14, 10, 0, 0, 0, cairo).toInstant();
        when(appointmentRepo.findActiveForDoctorInRange(any(), any(), any()))
                .thenReturn(List.of(new Appointment(UUID.randomUUID(), doctorId, apptStart, apptEnd, "Check", null, null, null, now)));

        // 09:00 is < 1h lead time from 08:30 (excluded); 09:30 has appointment (excluded); 10:00 has time-off (excluded);
        // only 10:30 - 11:00 remains!
        LocalDate monday = LocalDate.of(2026, 12, 14);
        List<DoctorDtos.AvailableSlotDto> slots = service.getAvailableSlots(doctor, monday, monday);
        assertEquals(1, slots.size());
        assertEquals("10:30", slots.get(0).localStartTime());
        assertEquals("11:00", slots.get(0).localEndTime());

        // Check schedule-wise validator directly on 10:30 (valid) vs 09:00 (lead time fail) vs 10:00 (time-off fail)
        when(timeOffRepo.findOverlapping(any(), eq(offStart), eq(offEnd)))
                .thenReturn(List.of(new DoctorTimeOff(doctorId, offStart, offEnd, "Meeting", now)));
        Instant validStart = ZonedDateTime.of(2026, 12, 14, 10, 30, 0, 0, cairo).toInstant();
        Instant validEnd = ZonedDateTime.of(2026, 12, 14, 11, 0, 0, 0, cairo).toInstant();
        when(timeOffRepo.findOverlapping(any(), eq(validStart), eq(validEnd))).thenReturn(List.of());

        assertTrue(service.isSlotBookableScheduleWise(doctor, validStart, validEnd));
        assertFalse(service.isSlotBookableScheduleWise(doctor, offStart, offEnd));
    }
}
