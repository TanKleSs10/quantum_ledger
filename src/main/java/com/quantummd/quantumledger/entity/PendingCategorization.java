package com.quantummd.quantumledger.entity;

import com.quantummd.quantumledger.support.TextNormalizers;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "pending_categorizations",
        indexes = @Index(
                name = "idx_pending_categorizations_movement_status",
                columnList = "movement_id,status"
        )
)
public class PendingCategorization {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Deprecated
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "identity_id")
    private UserChannelIdentity identity;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movement_id", nullable = false)
    private Movement movement;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suggested_category_id")
    private Category suggestedCategory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by_user_id")
    private User resolvedByUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_from_identity_id")
    private UserChannelIdentity resolvedFromIdentity;

    @Deprecated
    @Column(name = "original_description", length = 255)
    private String originalDescription;

    @Column(name = "suggested_keyword", length = 80)
    private String suggestedKeyword;

    @Column(precision = 5, scale = 2)
    private BigDecimal confidence;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PendingCategorizationStatus status = PendingCategorizationStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @PrePersist
    protected void onCreate() {
        normalizeForPersistence();
        this.createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        normalizeForPersistence();
    }

    private void normalizeForPersistence() {
        this.originalDescription = TextNormalizers.trimmedOriginal(this.originalDescription);
        this.suggestedKeyword = TextNormalizers.matchingKeyword(this.suggestedKeyword);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public UserChannelIdentity getIdentity() {
        return identity;
    }

    public void setIdentity(UserChannelIdentity identity) {
        this.identity = identity;
    }

    public Movement getMovement() {
        return movement;
    }

    public void setMovement(Movement movement) {
        this.movement = movement;
    }

    public Category getSuggestedCategory() {
        return suggestedCategory;
    }

    public void setSuggestedCategory(Category suggestedCategory) {
        this.suggestedCategory = suggestedCategory;
    }

    public User getResolvedByUser() {
        return resolvedByUser;
    }

    public void setResolvedByUser(User resolvedByUser) {
        this.resolvedByUser = resolvedByUser;
    }

    public UserChannelIdentity getResolvedFromIdentity() {
        return resolvedFromIdentity;
    }

    public void setResolvedFromIdentity(UserChannelIdentity resolvedFromIdentity) {
        this.resolvedFromIdentity = resolvedFromIdentity;
    }

    public String getOriginalDescription() {
        return originalDescription;
    }

    public void setOriginalDescription(String originalDescription) {
        this.originalDescription = TextNormalizers.trimmedOriginal(originalDescription);
    }

    public String getSuggestedKeyword() {
        return suggestedKeyword;
    }

    public void setSuggestedKeyword(String suggestedKeyword) {
        this.suggestedKeyword = TextNormalizers.matchingKeyword(suggestedKeyword);
    }

    public BigDecimal getConfidence() {
        return confidence;
    }

    public void setConfidence(BigDecimal confidence) {
        this.confidence = confidence;
    }

    public PendingCategorizationStatus getStatus() {
        return status;
    }

    public void setStatus(PendingCategorizationStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}
