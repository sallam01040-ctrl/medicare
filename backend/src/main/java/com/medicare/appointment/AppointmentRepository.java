package com.medicare.appointment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID>, JpaSpecificationExecutor<Appointment> {

    @Query("""
            SELECT a FROM Appointment a
            WHERE a.doctorId = :doctorId
              AND a.status IN ('PENDING', 'CONFIRMED')
              AND a.startAt < :rangeEnd
              AND a.endAt > :rangeStart
            ORDER BY a.startAt ASC
            """)
    List<Appointment> findActiveForDoctorInRange(@Param("doctorId") UUID doctorId,
                                                 @Param("rangeStart") Instant rangeStart,
                                                 @Param("rangeEnd") Instant rangeEnd);

    @Query("""
            SELECT COUNT(a) > 0 FROM Appointment a
            WHERE a.patientId = :patientId
              AND a.status IN ('PENDING', 'CONFIRMED')
              AND a.startAt < :endAt
              AND a.endAt > :startAt
              AND (:excludeId IS NULL OR a.id <> :excludeId)
            """)
    boolean existsPatientOverlap(@Param("patientId") UUID patientId,
                                 @Param("startAt") Instant startAt,
                                 @Param("endAt") Instant endAt,
                                 @Param("excludeId") UUID excludeId);

    @Query("""
            SELECT COUNT(a) > 0 FROM Appointment a
            WHERE a.doctorId = :doctorId
              AND a.status IN ('PENDING', 'CONFIRMED')
              AND a.startAt < :endAt
              AND a.endAt > :startAt
              AND (:excludeId IS NULL OR a.id <> :excludeId)
            """)
    boolean existsDoctorOverlap(@Param("doctorId") UUID doctorId,
                                @Param("startAt") Instant startAt,
                                @Param("endAt") Instant endAt,
                                @Param("excludeId") UUID excludeId);

    boolean existsByDoctorIdAndPatientIdAndStatusIn(UUID doctorId, UUID patientId, Collection<AppointmentStatus> statuses);

    List<Appointment> findAllByPatientIdAndStatusInOrderByStartAtAsc(UUID patientId, Collection<AppointmentStatus> statuses);

    List<Appointment> findAllByPatientIdAndStatusInOrderByStartAtDesc(UUID patientId, Collection<AppointmentStatus> statuses);

    List<Appointment> findAllByPatientIdOrderByStartAtDesc(UUID patientId);

    List<Appointment> findAllByDoctorIdAndStatusOrderByStartAtAsc(UUID doctorId, AppointmentStatus status);

    List<Appointment> findAllByDoctorIdAndStatusInOrderByStartAtAsc(UUID doctorId, Collection<AppointmentStatus> statuses);

    List<Appointment> findAllByDoctorIdAndStatusInOrderByStartAtDesc(UUID doctorId, Collection<AppointmentStatus> statuses);

    List<Appointment> findAllByDoctorIdOrderByStartAtDesc(UUID doctorId);

    @Query("""
            SELECT a FROM Appointment a
            WHERE a.status = com.medicare.appointment.AppointmentStatus.CONFIRMED
              AND a.reminderSentAt IS NULL
              AND a.startAt > :now
              AND a.startAt <= :windowEnd
            """)
    List<Appointment> findDueForReminder(@Param("now") Instant now, @Param("windowEnd") Instant windowEnd);

    long countByStatus(AppointmentStatus status);

    long countByDoctorIdAndStatus(UUID doctorId, AppointmentStatus status);

    @Query("""
            SELECT a FROM Appointment a
            WHERE (:status IS NULL OR a.status = :status)
              AND (:doctorId IS NULL OR a.doctorId = :doctorId)
              AND (:patientId IS NULL OR a.patientId = :patientId)
              AND (:fromAt IS NULL OR a.startAt >= :fromAt)
              AND (:toAt IS NULL OR a.startAt <= :toAt)
            ORDER BY a.startAt DESC
            """)
    Page<Appointment> adminSearch(@Param("status") AppointmentStatus status,
                                  @Param("doctorId") UUID doctorId,
                                  @Param("patientId") UUID patientId,
                                  @Param("fromAt") Instant fromAt,
                                  @Param("toAt") Instant toAt,
                                  Pageable pageable);

    @Query(value = """
            SELECT to_char(date_trunc('day', start_at AT TIME ZONE 'UTC'), 'YYYY-MM-DD') AS day_key,
                   COUNT(*) AS cnt
            FROM appointments
            WHERE start_at >= :since AND start_at <= :until
            GROUP BY day_key
            ORDER BY day_key ASC
            """, nativeQuery = true)
    List<Object[]> countDailyActivity(@Param("since") Instant since, @Param("until") Instant until);
}
