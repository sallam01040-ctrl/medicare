package com.medicare.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole(Role role);

    long countByRoleAndStatus(Role role, UserStatus status);

    @Query("""
            SELECT u FROM User u
            WHERE (:role IS NULL OR u.role = :role)
              AND (:status IS NULL OR u.status = :status)
              AND (:query IS NULL OR :query = ''
                   OR lower(u.fullName) LIKE lower(concat('%', :query, '%'))
                   OR lower(u.email) LIKE lower(concat('%', :query, '%')))
            ORDER BY u.createdAt DESC
            """)
    Page<User> searchUsers(@Param("query") String query,
                           @Param("role") Role role,
                           @Param("status") UserStatus status,
                           Pageable pageable);

    @Query(value = """
            SELECT to_char(date_trunc('month', created_at AT TIME ZONE 'UTC'), 'YYYY-MM') AS month_key,
                   role,
                   COUNT(*) AS cnt
            FROM users
            WHERE created_at >= :since
            GROUP BY month_key, role
            ORDER BY month_key ASC
            """, nativeQuery = true)
    List<Object[]> countMonthlyUserGrowth(@Param("since") java.time.Instant since);
}
