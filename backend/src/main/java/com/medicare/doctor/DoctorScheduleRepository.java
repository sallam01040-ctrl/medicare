package com.medicare.doctor;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, UUID> {
    List<DoctorSchedule> findAllByDoctorIdOrderByDayOfWeekAscStartTimeAsc(UUID doctorId);
    List<DoctorSchedule> findAllByDoctorIdAndDayOfWeekOrderByStartTimeAsc(UUID doctorId, int dayOfWeek);
    void deleteAllByDoctorId(UUID doctorId);
}
