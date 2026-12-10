package com.medicare.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {

    boolean existsByAppointmentId(UUID appointmentId);

    Optional<Review> findByAppointmentId(UUID appointmentId);

    List<Review> findAllByAppointmentIdIn(Collection<UUID> appointmentIds);

    Page<Review> findAllByDoctorIdOrderByCreatedAtDesc(UUID doctorId, Pageable pageable);

    @Query("SELECT COALESCE(AVG(r.rating), 0), COUNT(r) FROM Review r WHERE r.doctorId = :doctorId")
    Object[] getDoctorRatingSummary(@Param("doctorId") UUID doctorId);

    @Query("SELECT r.doctorId, AVG(r.rating), COUNT(r) FROM Review r WHERE r.doctorId IN :doctorIds GROUP BY r.doctorId")
    List<Object[]> getDoctorRatingSummaries(@Param("doctorIds") Collection<UUID> doctorIds);
}
