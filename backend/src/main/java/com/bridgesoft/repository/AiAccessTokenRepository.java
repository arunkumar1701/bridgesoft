package com.bridgesoft.repository;

import com.bridgesoft.entity.AiAccessToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AiAccessTokenRepository extends JpaRepository<AiAccessToken, UUID> {
    /** Locate active, non-expired token by client id for lookup support */
    Optional<AiAccessToken> findByClientIdAndActiveTrue(String clientId);
}
