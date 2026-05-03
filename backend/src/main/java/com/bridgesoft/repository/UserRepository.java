package com.bridgesoft.repository;

import com.bridgesoft.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhoneNumber(String phoneNumber);
    long countByIsActive(boolean isActive);
    long countByCreatedAtAfter(java.time.LocalDateTime date);

    @Query("SELECT u.role.name, COUNT(u) FROM User u GROUP BY u.role.name")
    List<Object[]> countUsersByRole();

    // Optimized paginated fetch — joins role in single query (no N+1)
    @Query(value = "SELECT u FROM User u JOIN FETCH u.role",
           countQuery = "SELECT COUNT(u) FROM User u")
    Page<User> findAllWithRole(Pageable pageable);

    @Query(value = "SELECT u FROM User u JOIN FETCH u.role WHERE LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')) OR u.phoneNumber LIKE CONCAT('%', :query, '%')",
           countQuery = "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%')) OR u.phoneNumber LIKE CONCAT('%', :query, '%')")
    Page<User> searchUsers(String query, Pageable pageable);
}
