package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.*;
import com.quantummd.quantumledger.repository.NotificationQueueItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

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

    @Transactional(readOnly = true)
    public List<NotificationQueueItem> findDue(LocalDateTime now) {
        return repository.findTop20ByStatusAndScheduledAtLessThanEqualOrderByScheduledAtAsc(
                NotificationQueueStatus.PENDING,
                now
        );
    }

    @Transactional
    public void markSent(NotificationQueueItem item, LocalDateTime sentAt) {
        item.setAttempts(item.getAttempts() + 1);
        item.setStatus(NotificationQueueStatus.SENT);
        item.setSentAt(sentAt);
        item.setLastErrorCode(null);
        repository.save(item);
    }

    @Transactional
    public void markFailed(NotificationQueueItem item, String errorCode) {
        item.setAttempts(item.getAttempts() + 1);
        item.setStatus(NotificationQueueStatus.FAILED);
        item.setLastErrorCode(errorCode);
        repository.save(item);
    }

    @Transactional
    public void cancel(NotificationQueueItem item) {
        item.setStatus(NotificationQueueStatus.CANCELLED);
        repository.save(item);
    }
}
