package com.quantummd.quantumledger.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notification_queue_items",
        indexes = @Index(name = "idx_notifications_status_schedule", columnList = "status,scheduled_at"))
public class NotificationQueueItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "movement_draft_id", nullable = false)
    private MovementDraft movementDraft;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "destination_identity_id", nullable = false)
    private UserChannelIdentity destinationIdentity;
    @Enumerated(EnumType.STRING) @Column(name = "notification_type", nullable = false, length = 30)
    private NotificationType notificationType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15) private NotificationQueueStatus status;
    @Column(name = "scheduled_at", nullable = false) private LocalDateTime scheduledAt;
    @Column(nullable = false) private int attempts;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
    public MovementDraft getMovementDraft() { return movementDraft; }
    public void setMovementDraft(MovementDraft value) { movementDraft = value; }
    public void setDestinationIdentity(UserChannelIdentity value) { destinationIdentity = value; }
    public void setNotificationType(NotificationType value) { notificationType = value; }
    public NotificationQueueStatus getStatus() { return status; }
    public void setStatus(NotificationQueueStatus value) { status = value; }
    public void setScheduledAt(LocalDateTime value) { scheduledAt = value; }
    public void setAttempts(int value) { attempts = value; }
}
