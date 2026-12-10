package com.medicare.patient;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {

    @Query("SELECT p FROM Patient p JOIN FETCH p.user WHERE p.userId = :id")
    Optional<Patient> findWithUserById(@Param("id") UUID id);
}
