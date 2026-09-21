package com.quantummd.quantumledger.service.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseListResponse;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseResponse;
import com.quantummd.quantumledger.usecase.ExpensesUseCase;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class ExpensesCommand implements ChatCommand {
    private static final Logger log = LoggerFactory.getLogger(ExpensesCommand.class);
    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;

    private final ExpensesUseCase expensesUseCase;

    public ExpensesCommand(ExpensesUseCase expensesUseCase) {
        this.expensesUseCase = expensesUseCase;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String raw = commandPayload(incoming.rawText());
        log.debug("event=command_execution outcome=started command=/gastos channel={} hasLimit={}",
                incoming.channel(), !raw.isBlank());

        int limit;
        try {
            limit = parseLimit(raw);
            ExpenseListResponse expenses = expensesUseCase.listCurrentPeriodExpenses(
                    incoming.channel(),
                    incoming.externalUserId(),
                    limit
            );

            return formatExpenses(expenses, limit);
        } catch (NumberFormatException exception) {
            log.debug("event=command_execution outcome=rejected command=/gastos reason=invalid_limit");
            return "La cantidad debe ser un número entero. Ejemplo: /gastos 10";
        } catch (IllegalArgumentException exception) {
            log.debug("event=command_execution outcome=rejected command=/gastos reason=business_validation");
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
                    .append(expense.publicCode())
                    .append(" | ")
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
