package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.*;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationQueueItemRepository extends JpaRepository<NotificationQueueItem, Long> {
    List<NotificationQueueItem> findByMovementDraftAndStatus(MovementDraft draft, NotificationQueueStatus status);

    @EntityGraph(attributePaths = {"movementDraft", "movementDraft.sourceAccount", "destinationIdentity"})
    List<NotificationQueueItem> findTop20ByStatusAndScheduledAtLessThanEqualOrderByScheduledAtAsc(
            NotificationQueueStatus status,
            LocalDateTime scheduledAt
    );
}
