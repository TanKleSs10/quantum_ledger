package com.quantummd.quantumledger.entity;

import com.quantummd.quantumledger.support.TextNormalizers;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "movement_import_lines",
        uniqueConstraints = @UniqueConstraint(columnNames = {"import_batch_id", "line_number"}),
        indexes = @Index(
                name = "idx_movement_import_lines_batch_status",
                columnList = "import_batch_id,status"
        )
)
public class MovementImportLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "import_batch_id", nullable = false)
    private MovementImportBatch importBatch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_account_id")
    private Account sourceAccount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_account_id")
    private Account destinationAccount;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movement_id", unique = true)
    private Movement movement;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MovementImportLineStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", length = 10)
    private MovementType movementType;

    @Column(precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "movement_date")
    private LocalDate movementDate;

    @Column(length = 255)
    private String description;

    @Column(name = "raw_input", nullable = false, length = 500)
    private String rawInput;

    @Column(name = "error_code", length = 50)
    private String errorCode;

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
        this.description = TextNormalizers.trimmedOriginal(this.description);
        this.errorCode = TextNormalizers.enumKey(this.errorCode);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public MovementImportBatch getImportBatch() {
        return importBatch;
    }

    public void setImportBatch(MovementImportBatch importBatch) {
        this.importBatch = importBatch;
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

    public Movement getMovement() {
        return movement;
    }

    public void setMovement(Movement movement) {
        this.movement = movement;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }

    public MovementImportLineStatus getStatus() {
        return status;
    }

    public void setStatus(MovementImportLineStatus status) {
        this.status = status;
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

    public LocalDate getMovementDate() {
        return movementDate;
    }

    public void setMovementDate(LocalDate movementDate) {
        this.movementDate = movementDate;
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

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = TextNormalizers.enumKey(errorCode);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
