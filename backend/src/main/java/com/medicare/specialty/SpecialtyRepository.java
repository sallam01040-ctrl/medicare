package com.medicare.specialty;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SpecialtyRepository extends JpaRepository<Specialty, UUID> {

    List<Specialty> findAllByActiveTrueOrderByNameEnAsc();

    List<Specialty> findAllByOrderByNameEnAsc();

    boolean existsByNameEnIgnoreCase(String nameEn);

    boolean existsByNameArIgnoreCase(String nameAr);

    boolean existsByNameEnIgnoreCaseAndIdNot(String nameEn, UUID id);

    boolean existsByNameArIgnoreCaseAndIdNot(String nameAr, UUID id);
}
