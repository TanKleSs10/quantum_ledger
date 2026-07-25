package com.quantummd.quantumledger.entity;

import com.quantummd.quantumledger.support.TextNormalizers;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "financial_profiles",
        indexes = @Index(name = "idx_financial_profiles_user_active", columnList = "user_id,is_active")
)
public class FinancialProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "normalized_name", nullable = false, length = 100)
    private String normalizedName;

    @Deprecated
    @Column(name = "monthly_budget", precision = 10, scale = 2)
    private BigDecimal monthlyBudget;

    @Deprecated
    @Column(name = "savings_floor", precision = 10, scale = 2)
    private BigDecimal savingsFloor;

    @Column(name = "period_start_day", nullable = false)
    private Integer periodStartDay;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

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
        this.name = TextNormalizers.trimmedOriginal(this.name);
        this.normalizedName = TextNormalizers.matchingKeyword(this.name);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = TextNormalizers.trimmedOriginal(name);
        this.normalizedName = TextNormalizers.matchingKeyword(name);
    }

    public String getNormalizedName() {
        return normalizedName;
    }

    public void setNormalizedName(String normalizedName) {
        this.normalizedName = TextNormalizers.matchingKeyword(normalizedName);
    }

    public BigDecimal getMonthlyBudget() {
        return monthlyBudget;
    }

    public void setMonthlyBudget(BigDecimal monthlyBudget) {
        this.monthlyBudget = monthlyBudget;
    }

    public BigDecimal getSavingsFloor() {
        return savingsFloor;
    }

    public void setSavingsFloor(BigDecimal savingsFloor) {
        this.savingsFloor = savingsFloor;
    }

    public Integer getPeriodStartDay() {
        return periodStartDay;
    }

    public void setPeriodStartDay(Integer periodStartDay) {
        this.periodStartDay = periodStartDay;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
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
}
