package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.CategorizationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ExpenseDTOs {
    private ExpenseDTOs() {
    }

    public record ExpensePeriod(
            LocalDate startDate,
            LocalDate endDate
    ) {
    }

    public record ExpenseResponse(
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
            BigDecimal monthlyBudget,
            BigDecimal savingsFloor,
            ExpenseListResponse expenses
    ) {
    }
}
