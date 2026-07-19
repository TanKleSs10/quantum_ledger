package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.service.ExpensesService;
import com.quantummd.quantumledger.service.ExpensesService.ExpenseListResponse;
import com.quantummd.quantumledger.service.ExpensesService.ExpensePeriod;
import com.quantummd.quantumledger.service.ExpensesService.ExpenseResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class SummaryCommand implements ChatCommand {

    private final ExpensesService expensesService;

    public SummaryCommand(ExpensesService expensesService) {
        this.expensesService = expensesService;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        System.out.println("[SummaryCommand] executing /resumen for channel="
                + incoming.channel()
                + ", externalUserId=" + incoming.externalUserId());

        try {
            FinancialProfile profile = expensesService.findActiveProfile(
                    incoming.channel(),
                    incoming.externalUserId()
            );
            ExpensePeriod period = expensesService.currentPeriod(profile);
            ExpenseListResponse expensesResponse = expensesService.listExpensesByPeriod(profile, period, null);

            return formatSummary(profile, expensesResponse);
        } catch (IllegalArgumentException exception) {
            System.out.println("[SummaryCommand] summary failed: error='" + exception.getMessage() + "'");
            return exception.getMessage();
        }
    }

    private String formatSummary(FinancialProfile profile, ExpenseListResponse expensesResponse) {
        List<ExpenseResponse> expenses = expensesResponse.expenses();
        BigDecimal total = expenses.stream()
                .map(this::amountOrZero)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> totalsByCategory = expenses.stream()
                .filter(expense -> expense.categorizationStatus() == CategorizationStatus.CONFIRMED)
                .collect(Collectors.groupingBy(
                        this::categoryName,
                        Collectors.reducing(BigDecimal.ZERO, this::amountOrZero, BigDecimal::add)
                ));
        long pendingCount = expenses.stream()
                .filter(expense -> expense.categorizationStatus() == CategorizationStatus.PENDING)
                .count();

        BigDecimal monthlyBudget = amountOrZero(profile.getMonthlyBudget());
        BigDecimal remainingBudget = monthlyBudget.subtract(total);

        StringBuilder message = new StringBuilder("Resumen de tu corte actual")
                .append("\nPeriodo: ")
                .append(expensesResponse.period().startDate())
                .append(" a ")
                .append(expensesResponse.period().endDate())
                .append("\nTotal gastado: $")
                .append(formatAmount(total))
                .append("\nPresupuesto mensual: $")
                .append(formatAmount(monthlyBudget))
                .append("\nDisponible del presupuesto: $")
                .append(formatAmount(remainingBudget))
                .append("\nAhorro objetivo: $")
                .append(formatAmount(profile.getSavingsFloor()));

        if (pendingCount > 0) {
            message.append("\nPendientes de categorizar: ")
                    .append(pendingCount)
                    .append("\nCompleta esos gastos con /categoria para que el análisis por categoría sea preciso.");
        }

        if (expenses.isEmpty()) {
            return message
                    .append("\n\nNo encontré gastos registrados en este corte.")
                    .toString();
        }

        if (totalsByCategory.isEmpty()) {
            return message
                    .append("\n\nTodavía no hay gastos con categoría confirmada en este corte.")
                    .toString();
        }

        message.append("\n\nGastos por categoría:");
        totalsByCategory.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .forEach(entry -> message.append("\n- ")
                        .append(entry.getKey())
                        .append(": $")
                        .append(formatAmount(entry.getValue())));

        return message.toString();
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

    private String formatAmount(BigDecimal value) {
        return amountOrZero(value).stripTrailingZeros().toPlainString();
    }
}
