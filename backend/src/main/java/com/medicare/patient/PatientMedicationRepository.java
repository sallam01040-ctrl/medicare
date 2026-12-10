package com.medicare.patient;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientMedicationRepository extends JpaRepository<PatientMedication, UUID> {
    List<PatientMedication> findAllByPatientIdOrderByActiveDescCreatedAtDesc(UUID patientId);
    List<PatientMedication> findAllByPatientIdAndActiveOrderByCreatedAtDesc(UUID patientId, boolean active);
    Optional<PatientMedication> findByIdAndPatientId(UUID id, UUID patientId);
}
