package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.service.MovementService;
import com.quantummd.quantumledger.service.MovementService.MovementResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;

@Component
public class CategorizationCommand implements ChatCommand {
    private final MovementService movementService;

    public CategorizationCommand(MovementService movementService) {
        this.movementService = movementService;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String text = incoming.rawText() == null ? "" : incoming.rawText().trim();
        String[] commandParts = text.split("\\s+", 3);
        System.out.println("[CategorizationCommand] executing /categoria: externalUserId="
                + incoming.externalUserId()
                + ", rawText='" + text + "'");

        if (commandParts.length < 2) {
            return help();
        }

        String subcommand = commandParts[1].toLowerCase(Locale.ROOT);
        String raw = commandParts.length == 3 ? commandParts[2].trim() : "";

        try {
            return switch (subcommand) {
                case "aceptar" -> formatResolved(movementService.acceptPendingCategory(
                        incoming.channel(),
                        incoming.externalUserId()
                ));
                case "elegir" -> formatResolved(movementService.choosePendingCategory(
                        incoming.channel(),
                        incoming.externalUserId(),
                        raw
                ));
                case "sugerir" -> formatSuggestion(movementService.suggestPendingCategory(
                        incoming.channel(),
                        incoming.externalUserId(),
                        raw
                ));
                case "ayuda" -> help();
                default -> "No reconozco ese subcomando. Usa /categoria ayuda para ver las opciones.";
            };
        } catch (IllegalArgumentException exception) {
            System.out.println("[CategorizationCommand] categorization failed: error='" + exception.getMessage() + "'");
            return exception.getMessage();
        }
    }

    private String formatResolved(MovementResult result) {
        Movement movement = result.movement();
        return """
                Listo, confirmé la categoría.

                Gasto: $%s en %s
                Categoría: %s
                Keyword guardada: %s
                """.formatted(
                formatAmount(movement.getAmount()),
                movement.getAccount().getAlias(),
                categoryName(movement.getCategory()),
                result.keyword() == null ? "sin keyword" : result.keyword()
        );
    }

    private String formatSuggestion(MovementResult result) {
        return """
                Tengo una nueva sugerencia:

                Categoría: %s

                Responde:
                /categoria aceptar
                /categoria elegir [categoría]
                """.formatted(categoryName(result.suggestedCategory()));
    }

    private String help() {
        return """
                Para resolver un gasto pendiente usa:

                /categoria aceptar
                Confirma la categoría sugerida.

                /categoria elegir [categoría]
                Asigna una categoría manualmente.

                /categoria sugerir [descripción más detallada]
                Pide otra sugerencia con más contexto.
                """;
    }

    private String formatAmount(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }

    private String categoryName(Category category) {
        return category == null ? "categoria pendiente" : category.getName();
    }
}
