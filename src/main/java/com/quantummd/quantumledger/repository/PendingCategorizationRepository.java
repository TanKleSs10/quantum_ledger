package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.PendingCategorization;
import com.quantummd.quantumledger.entity.PendingCategorizationStatus;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface PendingCategorizationRepository extends JpaRepository<PendingCategorization, Long> {
    @EntityGraph(attributePaths = {"movement", "suggestedCategory"})
    List<PendingCategorization> findByMovement_FinancialProfileAndStatusOrderByCreatedAtAsc(
            FinancialProfile financialProfile,
            PendingCategorizationStatus status
    );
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

    List<PendingCategorization> findByMovementAndStatus(
            Movement movement,
            PendingCategorizationStatus status
    );

    Optional<PendingCategorization> findFirstByMovementOrderByCreatedAtDesc(Movement movement);

    @EntityGraph(attributePaths = {"movement", "movement.sourceAccount", "suggestedCategory"})
    Optional<PendingCategorization>
    findFirstByMovement_FinancialProfileAndMovement_PublicCodeAndStatusOrderByCreatedAtDesc(
            FinancialProfile financialProfile,
            String publicCode,
            PendingCategorizationStatus status
    );
}
