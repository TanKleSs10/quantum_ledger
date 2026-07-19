package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.service.ExpensesService;
import com.quantummd.quantumledger.service.ExpensesService.ExpenseListResponse;
import com.quantummd.quantumledger.service.ExpensesService.ExpensePeriod;
import com.quantummd.quantumledger.service.ExpensesService.ExpenseResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class ExpensesCommand implements ChatCommand {
    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;

    private final ExpensesService expensesService;

    public ExpensesCommand(ExpensesService expensesService) {
        this.expensesService = expensesService;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String raw = commandPayload(incoming.rawText());
        System.out.println("[ExpensesCommand] executing /gastos for channel="
                + incoming.channel()
                + ", externalUserId=" + incoming.externalUserId()
                + ", raw='" + raw + "'");

        int limit;
        try {
            limit = parseLimit(raw);
            FinancialProfile profile = expensesService.findActiveProfile(
                    incoming.channel(),
                    incoming.externalUserId()
            );
            ExpensePeriod period = expensesService.currentPeriod(profile);
            ExpenseListResponse expenses = expensesService.listExpensesByPeriod(profile, period, limit);

            return formatExpenses(expenses, limit);
        } catch (NumberFormatException exception) {
            System.out.println("[ExpensesCommand] invalid limit received");
            return "La cantidad debe ser un número entero. Ejemplo: /gastos 10";
        } catch (IllegalArgumentException exception) {
            System.out.println("[ExpensesCommand] list expenses failed: error='" + exception.getMessage() + "'");
            return exception.getMessage();
        }
    }

    private String commandPayload(String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        String[] parts = text.split("\\s+", 2);
        return parts.length == 2 ? parts[1].trim() : "";
    }

    private int parseLimit(String raw) {
        if (raw.isBlank()) {
            return DEFAULT_LIMIT;
        }

        int limit = Integer.parseInt(raw);
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new IllegalArgumentException("La cantidad debe estar entre 1 y " + MAX_LIMIT + ". Ejemplo: /gastos 10");
        }

        return limit;
    }

    private String formatExpenses(ExpenseListResponse expensesResponse, int limit) {
        List<ExpenseResponse> expenses = expensesResponse.expenses();
        if (expenses.isEmpty()) {
            return "No encontré gastos registrados en tu corte actual.";
        }

        StringBuilder message = new StringBuilder("Estos son tus últimos ")
                .append(Math.min(expenses.size(), limit))
                .append(" gastos del corte ")
                .append(expensesResponse.period().startDate())
                .append(" a ")
                .append(expensesResponse.period().endDate())
                .append(":");

        for (ExpenseResponse expense : expenses) {
            message.append("\n- ")
                    .append(expense.movementDate())
                    .append(" | $")
                    .append(formatAmount(expense.amount()))
                    .append(" | ")
                    .append(displayText(expense.description()))
                    .append(" | ")
                    .append(displayText(expense.accountAlias()))
                    .append(" | ")
                    .append(displayText(expense.categoryName()));
        }

        return message.toString();
    }

    private String formatAmount(BigDecimal value) {
        if (value == null) {
            return "0";
        }

        return value.stripTrailingZeros().toPlainString();
    }

    private String displayText(String value) {
        return value == null || value.isBlank() ? "sin detalle" : value;
    }
}
