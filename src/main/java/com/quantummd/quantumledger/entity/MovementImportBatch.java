package com.quantummd.quantumledger.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Locale;

@Entity
@Table(
        name = "movement_import_batches",
        uniqueConstraints = @UniqueConstraint(columnNames = {"financial_profile_id", "public_code"}),
        indexes = @Index(
                name = "idx_movement_import_batches_profile_hash_created",
                columnList = "financial_profile_id,content_hash,created_at"
        )
)
public class MovementImportBatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financial_profile_id", nullable = false)
    private FinancialProfile financialProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origin_identity_id")
    private UserChannelIdentity originIdentity;

    @Column(name = "public_code", nullable = false, length = 5)
    private String publicCode;

    @Column(name = "idempotency_key", length = 160)
    private String idempotencyKey;

    @Column(name = "content_hash", nullable = false, length = 64)
    private String contentHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MovementImportBatchStatus status = MovementImportBatchStatus.PREVIEW;

    @Column(name = "total_lines", nullable = false)
    private int totalLines;

    @Column(name = "valid_lines", nullable = false)
    private int validLines;

    @Column(name = "invalid_lines", nullable = false)
    private int invalidLines;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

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
        this.publicCode = normalizeUppercase(this.publicCode);
        this.idempotencyKey = trimToNull(this.idempotencyKey);
        this.contentHash = normalizeLowercase(this.contentHash);
    }

    private String normalizeUppercase(String value) {
        String normalized = trimToNull(value);
        return normalized == null ? null : normalized.toUpperCase(Locale.ROOT);
    }

    private String normalizeLowercase(String value) {
        String normalized = trimToNull(value);
        return normalized == null ? null : normalized.toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public FinancialProfile getFinancialProfile() {
        return financialProfile;
    }

    public void setFinancialProfile(FinancialProfile financialProfile) {
        this.financialProfile = financialProfile;
    }

    public UserChannelIdentity getOriginIdentity() {
        return originIdentity;
    }

    public void setOriginIdentity(UserChannelIdentity originIdentity) {
        this.originIdentity = originIdentity;
    }

    public String getPublicCode() {
        return publicCode;
    }

    public void setPublicCode(String publicCode) {
        this.publicCode = normalizeUppercase(publicCode);
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = trimToNull(idempotencyKey);
    }

    public String getContentHash() {
        return contentHash;
    }

    public void setContentHash(String contentHash) {
        this.contentHash = normalizeLowercase(contentHash);
    }

    public MovementImportBatchStatus getStatus() {
        return status;
    }

    public void setStatus(MovementImportBatchStatus status) {
        this.status = status;
    }

    public int getTotalLines() {
        return totalLines;
    }

    public void setTotalLines(int totalLines) {
        this.totalLines = totalLines;
    }

    public int getValidLines() {
        return validLines;
    }

    public void setValidLines(int validLines) {
        this.validLines = validLines;
    }

    public int getInvalidLines() {
        return invalidLines;
    }

    public void setInvalidLines(int invalidLines) {
        this.invalidLines = invalidLines;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }

    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
