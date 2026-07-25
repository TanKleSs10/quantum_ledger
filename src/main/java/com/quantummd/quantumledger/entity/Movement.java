package com.quantummd.quantumledger.entity;

import com.quantummd.quantumledger.support.TextNormalizers;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

@Entity
@Table(
        name = "movements",
        uniqueConstraints = @UniqueConstraint(columnNames = {"financial_profile_id", "public_code"}),
        indexes = {
                @Index(name = "idx_movements_profile_date", columnList = "financial_profile_id,movement_date"),
                @Index(name = "idx_movements_profile_status_date", columnList = "financial_profile_id,status,movement_date"),
                @Index(name = "idx_movements_category", columnList = "category_id")
        }
)
public class Movement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "financial_profile_id", nullable = false)
    private FinancialProfile financialProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_account_id")
    private Account sourceAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_account_id")
    private Account destinationAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_from_identity_id")
    private UserChannelIdentity createdFromIdentity;

    @Column(name = "public_code", nullable = false, length = 5)
    private String publicCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MovementStatus status = MovementStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "categorization_status", nullable = false, length = 20)
    private CategorizationStatus categorizationStatus = CategorizationStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 10)
    private MovementType movementType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(name = "raw_input", nullable = false, length = 500)
    private String rawInput;

    @Column(name = "movement_date", nullable = false)
    private LocalDate movementDate;

    @Deprecated
    @Enumerated(EnumType.STRING)
    @Column(name = "movement_purpose", length = 20)
    private MovementPurpose movementPurpose;

    @Deprecated
    @Column(name = "is_fixed", nullable = false)
    private boolean fixed;

    @Deprecated
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Channel channel;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "voided_at")
    private LocalDateTime voidedAt;

    @PrePersist
    protected void onCreate() {
        normalizeForPersistence();
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        normalizeForPersistence();
        this.updatedAt = LocalDateTime.now();
    }

    private void normalizeForPersistence() {
        this.description = TextNormalizers.trimmedOriginal(this.description);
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

    public Account getSourceAccount() {
        return sourceAccount;
    }

    public void setSourceAccount(Account sourceAccount) {
        this.sourceAccount = sourceAccount;
    }

    public Account getDestinationAccount() {
        return destinationAccount;
    }

    public void setDestinationAccount(Account destinationAccount) {
        this.destinationAccount = destinationAccount;
    }

    @Deprecated
    public Account getAccount() {
        return sourceAccount;
    }

    @Deprecated
    public void setAccount(Account account) {
        this.sourceAccount = account;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public UserChannelIdentity getCreatedFromIdentity() {
        return createdFromIdentity;
    }

    public void setCreatedFromIdentity(UserChannelIdentity createdFromIdentity) {
        this.createdFromIdentity = createdFromIdentity;
    }

    public String getPublicCode() {
        return publicCode;
    }

    public void setPublicCode(String publicCode) {
        this.publicCode = publicCode == null ? null : publicCode.trim().toUpperCase(Locale.ROOT);
    }

    public MovementStatus getStatus() {
        return status;
    }

    public void setStatus(MovementStatus status) {
        this.status = status;
    }

    public CategorizationStatus getCategorizationStatus() {
        return categorizationStatus;
    }

    public void setCategorizationStatus(CategorizationStatus categorizationStatus) {
        this.categorizationStatus = categorizationStatus;
    }

    public MovementType getMovementType() {
        return movementType;
    }

    public void setMovementType(MovementType movementType) {
        this.movementType = movementType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = TextNormalizers.trimmedOriginal(description);
    }

    public String getRawInput() {
        return rawInput;
    }

    public void setRawInput(String rawInput) {
        this.rawInput = rawInput;
    }

    public LocalDate getMovementDate() {
        return movementDate;
    }

    public void setMovementDate(LocalDate movementDate) {
        this.movementDate = movementDate;
    }

    public MovementPurpose getMovementPurpose() {
        return movementPurpose;
    }

    public void setMovementPurpose(MovementPurpose movementPurpose) {
        this.movementPurpose = movementPurpose;
    }

    public boolean isFixed() {
        return fixed;
    }

    public void setFixed(boolean fixed) {
        this.fixed = fixed;
    }

    public Channel getChannel() {
        return channel;
    }

    public void setChannel(Channel channel) {
        this.channel = channel;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getVoidedAt() {
        return voidedAt;
    }

    public void setVoidedAt(LocalDateTime voidedAt) {
        this.voidedAt = voidedAt;
    }
}
