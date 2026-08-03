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
    @Column(name = "sent_at") private LocalDateTime sentAt;
    @Column(name = "last_error_code", length = 50) private String lastErrorCode;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }
    public MovementDraft getMovementDraft() { return movementDraft; }
    public void setMovementDraft(MovementDraft value) { movementDraft = value; }
    public void setDestinationIdentity(UserChannelIdentity value) { destinationIdentity = value; }
    public UserChannelIdentity getDestinationIdentity() { return destinationIdentity; }
    public void setNotificationType(NotificationType value) { notificationType = value; }
    public NotificationType getNotificationType() { return notificationType; }
    public NotificationQueueStatus getStatus() { return status; }
    public void setStatus(NotificationQueueStatus value) { status = value; }
    public void setScheduledAt(LocalDateTime value) { scheduledAt = value; }
    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int value) { attempts = value; }
    public void setSentAt(LocalDateTime value) { sentAt = value; }
    public void setLastErrorCode(String value) { lastErrorCode = value; }
}
