package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseListResponse;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpensePeriod;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseResponse;
import com.quantummd.quantumledger.dto.ExpenseDTOs.SummaryData;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.service.ExpensesService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class SummaryUseCase {
    private final FinancialAccessGuard financialAccessGuard;
    private final ExpensesService expensesService;

    public SummaryUseCase(
            FinancialAccessGuard financialAccessGuard,
            ExpensesService expensesService
    ) {
        this.financialAccessGuard = financialAccessGuard;
        this.expensesService = expensesService;
    }

    @Transactional(readOnly = true)
    public SummaryData getCurrentPeriodSummary(Channel channel, String externalId) {
        System.out.println("[SummaryUseCase] get current period summary started: channel="
                + channel
                + ", externalId=" + externalId);

        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        FinancialProfile profile = context.profile();
        ExpensePeriod period = expensesService.currentPeriod(profile);
        ExpenseListResponse expensesResponse =
                expensesService.listExpensesByPeriod(profile, period, null);

        BigDecimal totalExpenses = expensesResponse.expenses().stream()
                .map(this::amountOrZero)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> expensesByCategory = expensesResponse.expenses().stream()
                .filter(expense -> expense.categorizationStatus() == CategorizationStatus.CONFIRMED)
                .collect(Collectors.groupingBy(
                        this::categoryName,
                        Collectors.reducing(BigDecimal.ZERO, this::amountOrZero, BigDecimal::add)
                ));

        long pendingCategorizationCount = expensesResponse.expenses().stream()
                .filter(expense -> expense.categorizationStatus() == CategorizationStatus.PENDING)
                .count();

        BigDecimal monthlyBudget = profile.getMonthlyBudget();
        BigDecimal remainingBudget = monthlyBudget == null
                ? null
                : monthlyBudget.subtract(totalExpenses);

        return new SummaryData(
                period,
                expensesResponse.expenses().size(),
                totalExpenses,
                monthlyBudget,
                remainingBudget,
                profile.getSavingsFloor(),
                Map.copyOf(expensesByCategory),
                pendingCategorizationCount
        );
    }

    private BigDecimal amountOrZero(ExpenseResponse expense) {
        return amountOrZero(expense.amount());
    }

    private BigDecimal amountOrZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String categoryName(ExpenseResponse expense) {
        return expense.categoryName() == null || expense.categoryName().isBlank()
                ? "Pendiente"
                : expense.categoryName();
    }
}
