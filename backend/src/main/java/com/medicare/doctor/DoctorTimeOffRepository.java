package com.medicare.doctor;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoctorTimeOffRepository extends JpaRepository<DoctorTimeOff, UUID> {

    List<DoctorTimeOff> findAllByDoctorIdOrderByStartAtAsc(UUID doctorId);

    Optional<DoctorTimeOff> findByIdAndDoctorId(UUID id, UUID doctorId);

    @Query("""
            SELECT t FROM DoctorTimeOff t
            WHERE t.doctorId = :doctorId
              AND t.startAt < :rangeEnd
              AND t.endAt > :rangeStart
            ORDER BY t.startAt ASC
            """)
    List<DoctorTimeOff> findOverlapping(@Param("doctorId") UUID doctorId,
                                        @Param("rangeStart") Instant rangeStart,
                                        @Param("rangeEnd") Instant rangeEnd);
}
