package com.bridgesoft.repository;

import com.bridgesoft.entity.UserDashboard;
import com.bridgesoft.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserDashboardRepository extends JpaRepository<UserDashboard, UUID> {

    /** All dashboards owned by a user, ordered by sortOrder */
    List<UserDashboard> findByOwnerOrderBySortOrderAsc(User owner);

    /** Find a specific dashboard only if it belongs to this user (prevents cross-user access) */
    Optional<UserDashboard> findByIdAndOwner(UUID id, User owner);

    /** Count dashboards for a user */
    long countByOwner(User owner);
}
