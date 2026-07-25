package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.PendingCategorization;
import com.quantummd.quantumledger.entity.PendingCategorizationStatus;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PendingCategorizationRepository extends JpaRepository<PendingCategorization, Long> {
    @Deprecated
    Optional<PendingCategorization> findFirstByIdentityAndStatusOrderByCreatedAtDesc(
            UserChannelIdentity identity,
            PendingCategorizationStatus status
    );

    @EntityGraph(attributePaths = {"movement", "suggestedCategory"})
    Optional<PendingCategorization> findFirstByMovementAndStatusOrderByCreatedAtDesc(
            Movement movement,
            PendingCategorizationStatus status
    );

    @EntityGraph(attributePaths = {"movement", "suggestedCategory"})
    Optional<PendingCategorization>
    findFirstByMovement_FinancialProfileAndMovement_PublicCodeAndStatusOrderByCreatedAtDesc(
            FinancialProfile financialProfile,
            String publicCode,
            PendingCategorizationStatus status
    );
}
