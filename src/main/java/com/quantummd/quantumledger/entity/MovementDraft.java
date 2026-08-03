package com.quantummd.quantumledger.entity;

import com.quantummd.quantumledger.support.TextNormalizers;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

@Entity
@Table(name = "movement_drafts",
        uniqueConstraints = @UniqueConstraint(columnNames = {"financial_profile_id", "short_code"}),
        indexes = @Index(name = "idx_movement_drafts_profile_status", columnList = "financial_profile_id,status"))
public class MovementDraft {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "financial_profile_id", nullable = false)
    private FinancialProfile financialProfile;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "origin_identity_id")
    private UserChannelIdentity originIdentity;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "source_account_id")
    private Account sourceAccount;
    @OneToOne(fetch = FetchType.LAZY) @JoinColumn(name = "completed_movement_id", unique = true)
    private Movement completedMovement;
    @Column(name = "short_code", nullable = false, length = 5) private String shortCode;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private MovementDraftOperation operation;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12) private MovementDraftStatus status;
    @Enumerated(EnumType.STRING) @Column(name = "movement_type", nullable = false, length = 10) private MovementType movementType;
    @Column(precision = 19, scale = 2) private BigDecimal amount;
    @Column(name = "movement_date") private LocalDate movementDate;
    @Column(length = 255) private String description;
    @Column(name = "raw_input", nullable = false, length = 500) private String rawInput;
    @Column(name = "expires_at", nullable = false) private LocalDateTime expiresAt;
    @Column(name = "completed_at") private LocalDateTime completedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;

    @PrePersist void onCreate() { normalize(); createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { normalize(); updatedAt = LocalDateTime.now(); }
    private void normalize() {
        shortCode = shortCode == null ? null : shortCode.trim().toUpperCase(Locale.ROOT);
        description = TextNormalizers.trimmedOriginal(description);
        rawInput = rawInput == null ? "" : rawInput.trim();
    }

    public Long getId() { return id; }
    public FinancialProfile getFinancialProfile() { return financialProfile; }
    public void setFinancialProfile(FinancialProfile value) { financialProfile = value; }
    public UserChannelIdentity getOriginIdentity() { return originIdentity; }
    public void setOriginIdentity(UserChannelIdentity value) { originIdentity = value; }
    public Account getSourceAccount() { return sourceAccount; }
    public void setSourceAccount(Account value) { sourceAccount = value; }
    public Movement getCompletedMovement() { return completedMovement; }
    public void setCompletedMovement(Movement value) { completedMovement = value; }
    public String getShortCode() { return shortCode; }
    public void setShortCode(String value) { shortCode = value; }
    public MovementDraftOperation getOperation() { return operation; }
    public void setOperation(MovementDraftOperation value) { operation = value; }
    public MovementDraftStatus getStatus() { return status; }
    public void setStatus(MovementDraftStatus value) { status = value; }
    public MovementType getMovementType() { return movementType; }
    public void setMovementType(MovementType value) { movementType = value; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal value) { amount = value; }
    public LocalDate getMovementDate() { return movementDate; }
    public void setMovementDate(LocalDate value) { movementDate = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }
    public String getRawInput() { return rawInput; }
    public void setRawInput(String value) { rawInput = value; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime value) { expiresAt = value; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime value) { completedAt = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
