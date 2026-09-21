package com.quantummd.quantumledger.service.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.ExpenseDTOs.SummaryData;
import com.quantummd.quantumledger.usecase.SummaryUseCase;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Map;

@Component
public class SummaryCommand implements ChatCommand {
    private static final Logger log = LoggerFactory.getLogger(SummaryCommand.class);

    private final SummaryUseCase summaryUseCase;

    public SummaryCommand(SummaryUseCase summaryUseCase) {
        this.summaryUseCase = summaryUseCase;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String raw = commandPayload(incoming.rawText());
        log.debug("event=command_execution outcome=started command=/resumen channel={} hasArguments={}",
                incoming.channel(), !raw.isBlank());

        if (!raw.isBlank()) {
            return "/resumen no recibe parámetros por el momento.";
        }

        try {
            SummaryData summaryData = summaryUseCase.getCurrentPeriodSummary(
                    incoming.channel(),
                    incoming.externalUserId()
            );

            return formatSummary(summaryData);
        } catch (IllegalArgumentException exception) {
            log.debug("event=command_execution outcome=rejected command=/resumen reason=business_validation");
            return exception.getMessage();
        }
    }

    private String commandPayload(String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        String[] parts = text.split("\\s+", 2);
        return parts.length == 2 ? parts[1].trim() : "";
    }

    private String formatSummary(SummaryData summaryData) {
        StringBuilder message = new StringBuilder("Resumen de tu corte actual")
                .append("\nPeriodo: ")
                .append(summaryData.period().startDate())
                .append(" a ")
                .append(summaryData.period().endDate())
                .append("\nTotal gastado: $")
                .append(formatAmount(summaryData.totalExpenses()));

        appendBudget(message, summaryData);
        appendSavingsFloor(message, summaryData.savingsFloor());

        if (summaryData.pendingCategorizationCount() > 0) {
            message.append("\nPendientes de categorizar: ")
                    .append(summaryData.pendingCategorizationCount())
                    .append("\nCompleta esos gastos con /categoria para que el análisis por categoría sea preciso.");
        }

        if (summaryData.expenseCount() == 0) {
            return message
                    .append("\n\nNo encontré gastos registrados en este corte.")
                    .toString();
        }

        if (summaryData.expensesByCategory().isEmpty()) {
            return message
                    .append("\n\nTodavía no hay gastos con categoría confirmada en este corte.")
                    .toString();
        }

        message.append("\n\nGastos por categoría:");
        summaryData.expensesByCategory().entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .forEach(entry -> message.append("\n- ")
                        .append(entry.getKey())
                        .append(": $")
                        .append(formatAmount(entry.getValue())));

        return message.toString();
    }

    private void appendBudget(StringBuilder message, SummaryData summaryData) {
        if (summaryData.monthlyBudget() == null) {
            message.append("\nPresupuesto mensual: No configurado")
                    .append("\nConfigúralo con /perfil presupuesto [monto].");
            return;
        }

        message.append("\nPresupuesto mensual: $")
                .append(formatAmount(summaryData.monthlyBudget()))
                .append("\nDisponible del presupuesto: $")
                .append(formatAmount(summaryData.remainingBudget()));
    }

    private void appendSavingsFloor(StringBuilder message, BigDecimal savingsFloor) {
        if (savingsFloor == null) {
            message.append("\nAhorro objetivo: No configurado");
            return;
        }

        message.append("\nAhorro objetivo: $")
                .append(formatAmount(savingsFloor));
    }

    private String formatAmount(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
