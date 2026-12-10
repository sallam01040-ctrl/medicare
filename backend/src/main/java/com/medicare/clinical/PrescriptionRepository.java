package com.medicare.clinical;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PrescriptionRepository extends JpaRepository<Prescription, UUID> {

    @EntityGraph(attributePaths = "items")
    Optional<Prescription> findWithItemsById(UUID id);

    @EntityGraph(attributePaths = "items")
    List<Prescription> findAllByAppointmentIdOrderByIssuedAtDesc(UUID appointmentId);

    @EntityGraph(attributePaths = "items")
    List<Prescription> findAllByPatientIdOrderByIssuedAtDesc(UUID patientId);
}
