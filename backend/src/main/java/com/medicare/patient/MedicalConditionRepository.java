package com.medicare.patient;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MedicalConditionRepository extends JpaRepository<MedicalCondition, UUID> {
    List<MedicalCondition> findAllByPatientIdOrderByCreatedAtDesc(UUID patientId);
    Optional<MedicalCondition> findByIdAndPatientId(UUID id, UUID patientId);
}
