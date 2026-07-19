package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.PendingCategorization;
import com.quantummd.quantumledger.entity.PendingCategorizationStatus;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PendingCategorizationRepository extends JpaRepository<PendingCategorization, Long> {
    Optional<PendingCategorization> findFirstByIdentityAndStatusOrderByCreatedAtDesc(
            UserChannelIdentity identity,
            PendingCategorizationStatus status
    );
}
