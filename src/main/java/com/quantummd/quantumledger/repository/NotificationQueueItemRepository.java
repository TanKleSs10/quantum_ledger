package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationQueueItemRepository extends JpaRepository<NotificationQueueItem, Long> {
    List<NotificationQueueItem> findByMovementDraftAndStatus(MovementDraft draft, NotificationQueueStatus status);
}
