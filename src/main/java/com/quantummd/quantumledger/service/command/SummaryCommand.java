package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseListResponse;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseResponse;
import com.quantummd.quantumledger.dto.ExpenseDTOs.SummaryData;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.usecase.ExpensesUseCase;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class SummaryCommand implements ChatCommand {

    private final ExpensesUseCase expensesUseCase;

    public SummaryCommand(ExpensesUseCase expensesUseCase) {
        this.expensesUseCase = expensesUseCase;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        System.out.println("[SummaryCommand] executing /resumen for channel="
                + incoming.channel()
                + ", externalUserId=" + incoming.externalUserId());

        try {
            SummaryData summaryData = expensesUseCase.getCurrentPeriodSummaryData(
                    incoming.channel(),
                    incoming.externalUserId()
            );

            return formatSummary(summaryData);
        } catch (IllegalArgumentException exception) {
            System.out.println("[SummaryCommand] summary failed: error='" + exception.getMessage() + "'");
            return exception.getMessage();
        }
    }

    private String formatSummary(SummaryData summaryData) {
        ExpenseListResponse expensesResponse = summaryData.expenses();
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

        BigDecimal monthlyBudget = amountOrZero(summaryData.monthlyBudget());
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
                .append(formatAmount(summaryData.savingsFloor()));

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
