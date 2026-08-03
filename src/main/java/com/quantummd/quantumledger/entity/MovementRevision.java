package com.quantummd.quantumledger.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "movement_revisions",
        uniqueConstraints = @UniqueConstraint(columnNames = {"movement_id", "movement_version"}),
        indexes = @Index(name = "idx_movement_revisions_movement_created", columnList = "movement_id,created_at"))
public class MovementRevision {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "movement_id", nullable = false)
    private Movement movement;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "changed_by_user_id", nullable = false)
    private User changedByUser;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "changed_from_identity_id")
    private UserChannelIdentity changedFromIdentity;
    @Column(name = "movement_version", nullable = false) private long movementVersion;
    @Enumerated(EnumType.STRING) @Column(name = "change_type", nullable = false, length = 10)
    private MovementRevisionType changeType;
    @Column(length = 255) private String reason;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> snapshot;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); }

    public void setMovement(Movement value) { movement = value; }
    public void setChangedByUser(User value) { changedByUser = value; }
    public void setChangedFromIdentity(UserChannelIdentity value) { changedFromIdentity = value; }
    public void setMovementVersion(long value) { movementVersion = value; }
    public void setChangeType(MovementRevisionType value) { changeType = value; }
    public void setReason(String value) { reason = value; }
    public void setSnapshot(Map<String, Object> value) { snapshot = value; }
}
