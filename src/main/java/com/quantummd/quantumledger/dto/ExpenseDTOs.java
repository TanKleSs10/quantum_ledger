package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.CategorizationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class ExpenseDTOs {
    private ExpenseDTOs() {
    }

    public record ExpensePeriod(
            LocalDate startDate,
            LocalDate endDate
    ) {
    }

    public record ExpenseResponse(
            String publicCode,
            LocalDate movementDate,
            BigDecimal amount,
            String description,
            String accountAlias,
            String categoryName,
            CategorizationStatus categorizationStatus
    ) {
    }

    public record ExpenseListResponse(
            ExpensePeriod period,
            List<ExpenseResponse> expenses
    ) {
    }

    public record SummaryData(
            ExpensePeriod period,
            int expenseCount,
            BigDecimal totalExpenses,
            BigDecimal monthlyBudget,
            BigDecimal remainingBudget,
            BigDecimal savingsFloor,
            Map<String, BigDecimal> expensesByCategory,
            long pendingCategorizationCount
    ) {
    }
}
