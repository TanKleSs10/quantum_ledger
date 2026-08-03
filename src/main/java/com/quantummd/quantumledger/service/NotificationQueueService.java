package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.*;
import com.quantummd.quantumledger.repository.NotificationQueueItemRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class NotificationQueueService {
    private final NotificationQueueItemRepository repository;
    public NotificationQueueService(NotificationQueueItemRepository repository) { this.repository = repository; }
    public void scheduleDraftReminder(MovementDraft draft, UserChannelIdentity destination) {
        NotificationQueueItem item = new NotificationQueueItem();
        item.setMovementDraft(draft); item.setDestinationIdentity(destination);
        item.setNotificationType(NotificationType.DRAFT_REMINDER); item.setStatus(NotificationQueueStatus.PENDING);
        item.setScheduledAt(LocalDateTime.now().plusDays(1)); item.setAttempts(0); repository.save(item);
    }
    public void cancelPending(MovementDraft draft) {
        var items = repository.findByMovementDraftAndStatus(draft, NotificationQueueStatus.PENDING);
        items.forEach(item -> item.setStatus(NotificationQueueStatus.CANCELLED));
        repository.saveAll(items);
    }
}
