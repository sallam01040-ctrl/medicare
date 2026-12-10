package com.medicare.doctor;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DoctorRepository extends JpaRepository<Doctor, UUID> {

    boolean existsByLicenseNumberIgnoreCase(String licenseNumber);

    boolean existsByLicenseNumberIgnoreCaseAndUserIdNot(String licenseNumber, UUID userId);

    boolean existsBySpecialtyId(UUID specialtyId);

    long countByApprovalStatus(ApprovalStatus approvalStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Doctor d JOIN FETCH d.user JOIN FETCH d.specialty WHERE d.userId = :id")
    Optional<Doctor> findByIdForUpdate(@Param("id") UUID id);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.user JOIN FETCH d.specialty WHERE d.userId = :id")
    Optional<Doctor> findWithUserAndSpecialtyById(@Param("id") UUID id);

    @Query(value = """
            SELECT d FROM Doctor d
            JOIN FETCH d.user u
            JOIN FETCH d.specialty s
            WHERE d.approvalStatus = com.medicare.doctor.ApprovalStatus.APPROVED
              AND u.status = com.medicare.user.UserStatus.ACTIVE
              AND s.active = true
              AND (:specialtyId IS NULL OR s.id = :specialtyId)
              AND (:query IS NULL OR :query = ''
                   OR lower(u.fullName) LIKE lower(concat('%', :query, '%'))
                   OR lower(s.nameEn) LIKE lower(concat('%', :query, '%'))
                   OR lower(s.nameAr) LIKE lower(concat('%', :query, '%'))
                   OR lower(coalesce(d.clinicName, '')) LIKE lower(concat('%', :query, '%')))
            ORDER BY u.fullName ASC
            """,
            countQuery = """
            SELECT COUNT(d) FROM Doctor d
            JOIN d.user u
            JOIN d.specialty s
            WHERE d.approvalStatus = com.medicare.doctor.ApprovalStatus.APPROVED
              AND u.status = com.medicare.user.UserStatus.ACTIVE
              AND s.active = true
              AND (:specialtyId IS NULL OR s.id = :specialtyId)
              AND (:query IS NULL OR :query = ''
                   OR lower(u.fullName) LIKE lower(concat('%', :query, '%'))
                   OR lower(s.nameEn) LIKE lower(concat('%', :query, '%'))
                   OR lower(s.nameAr) LIKE lower(concat('%', :query, '%'))
                   OR lower(coalesce(d.clinicName, '')) LIKE lower(concat('%', :query, '%')))
            """)
    Page<Doctor> searchApprovedDoctors(@Param("query") String query,
                                       @Param("specialtyId") UUID specialtyId,
                                       Pageable pageable);

    @Query("""
            SELECT DISTINCT d FROM Doctor d
            JOIN FETCH d.user u
            JOIN FETCH d.specialty s
            JOIN DoctorSchedule ds ON ds.doctorId = d.userId
            WHERE d.approvalStatus = com.medicare.doctor.ApprovalStatus.APPROVED
              AND u.status = com.medicare.user.UserStatus.ACTIVE
              AND s.active = true
              AND ds.dayOfWeek = :dayOfWeek
              AND (:specialtyId IS NULL OR s.id = :specialtyId)
              AND (:query IS NULL OR :query = ''
                   OR lower(u.fullName) LIKE lower(concat('%', :query, '%'))
                   OR lower(s.nameEn) LIKE lower(concat('%', :query, '%'))
                   OR lower(s.nameAr) LIKE lower(concat('%', :query, '%'))
                   OR lower(coalesce(d.clinicName, '')) LIKE lower(concat('%', :query, '%')))
            ORDER BY u.fullName ASC
            """)
    List<Doctor> findApprovedDoctorsWithScheduleOnDay(@Param("query") String query,
                                                      @Param("specialtyId") UUID specialtyId,
                                                      @Param("dayOfWeek") int dayOfWeek);

    @Query(value = """
            SELECT d FROM Doctor d
            JOIN FETCH d.user u
            JOIN FETCH d.specialty s
            WHERE (:approvalStatus IS NULL OR d.approvalStatus = :approvalStatus)
              AND (:query IS NULL OR :query = ''
                   OR lower(u.fullName) LIKE lower(concat('%', :query, '%'))
                   OR lower(u.email) LIKE lower(concat('%', :query, '%'))
                   OR lower(d.licenseNumber) LIKE lower(concat('%', :query, '%')))
            ORDER BY d.createdAt DESC
            """,
            countQuery = """
            SELECT COUNT(d) FROM Doctor d
            JOIN d.user u
            WHERE (:approvalStatus IS NULL OR d.approvalStatus = :approvalStatus)
              AND (:query IS NULL OR :query = ''
                   OR lower(u.fullName) LIKE lower(concat('%', :query, '%'))
                   OR lower(u.email) LIKE lower(concat('%', :query, '%'))
                   OR lower(d.licenseNumber) LIKE lower(concat('%', :query, '%')))
            """)
    Page<Doctor> adminSearchDoctors(@Param("approvalStatus") ApprovalStatus approvalStatus,
                                    @Param("query") String query,
                                    Pageable pageable);
}
