package com.quantummd.quantumledger.service.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.CategoryDTOs.CategorizationResult;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryList;
import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.usecase.CategorizationUseCase;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class CategorizationCommand implements ChatCommand {
    private static final Logger log = LoggerFactory.getLogger(CategorizationCommand.class);
    private final CategorizationUseCase categorizationUseCase;

    public CategorizationCommand(CategorizationUseCase categorizationUseCase) {
        this.categorizationUseCase = categorizationUseCase;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String payload = commandPayload(incoming.rawText());
        log.debug("event=command_execution outcome=started command=/categoria channel={}", incoming.channel());

        if (payload.isBlank() || payload.equalsIgnoreCase("ayuda")) {
            return help();
        }

        if (payload.equalsIgnoreCase("listar")
                || payload.toLowerCase(Locale.ROOT).startsWith("listar,")) {
            return listCategories(incoming, payload);
        }

        String[] parts = payload.split(",", 3);
        if (parts.length < 2) {
            return invalidFormat();
        }

        String movementCode = parts[0].trim();
        String action = parts[1].trim().toLowerCase(Locale.ROOT);
        String argument = parts.length == 3 ? parts[2].trim() : "";

        if (!movementCode.matches("[A-Za-z0-9]{5}")) {
            return "El código del movimiento debe contener 5 caracteres. Ejemplo: M4K2Q.";
        }

        try {
            CategorizationResult result = switch (action) {
                case "aceptar" -> accept(incoming, movementCode, argument);
                case "elegir" -> choose(incoming, movementCode, argument);
                case "sugerir" -> suggest(incoming, movementCode, argument);
                default -> throw new IllegalArgumentException(
                        "No reconozco esa acción. Usa aceptar, elegir o sugerir."
                );
            };

            return formatResult(result);
        } catch (IllegalArgumentException exception) {
            log.debug("event=command_execution outcome=rejected command=/categoria reason=business_validation");
            return exception.getMessage();
        }
    }

    private CategorizationResult accept(
            IncomingMessageDTO incoming,
            String movementCode,
            String argument
    ) {
        if (!argument.isBlank()) {
            throw new IllegalArgumentException(
                    "Aceptar no recibe información adicional. Usa: /categoria " + movementCode + ", aceptar"
            );
        }

        return categorizationUseCase.accept(
                incoming.channel(),
                incoming.externalUserId(),
                movementCode
        );
    }

    private CategorizationResult choose(
            IncomingMessageDTO incoming,
            String movementCode,
            String categoryName
    ) {
        if (categoryName.isBlank()) {
            throw new IllegalArgumentException(
                    "Indica una categoría. Ejemplo: /categoria " + movementCode
                            + ", elegir, Salud > Consultas médicas"
            );
        }

        return categorizationUseCase.choose(
                incoming.channel(),
                incoming.externalUserId(),
                movementCode,
                categoryName
        );
    }

    private CategorizationResult suggest(
            IncomingMessageDTO incoming,
            String movementCode,
            String description
    ) {
        if (description.isBlank()) {
            throw new IllegalArgumentException(
                    "Agrega más detalle. Ejemplo: /categoria " + movementCode
                            + ", sugerir, fue una consulta médica"
            );
        }

        return categorizationUseCase.suggest(
                incoming.channel(),
                incoming.externalUserId(),
                movementCode,
                description
        );
    }

    private String formatResult(CategorizationResult result) {
        if (result.resolved()) {
            return "Listo, el movimiento " + result.movementCode()
                    + " quedó en la categoría " + result.categoryName() + ".";
        }

        StringBuilder response = new StringBuilder("El movimiento ")
                .append(result.movementCode())
                .append(" sigue pendiente de categoría.");

        if (result.detail() != null && !result.detail().isBlank()) {
            response.append("\n").append(result.detail());
        }

        if (result.categoryName() != null && !result.categoryName().isBlank()) {
            response.append("\n\nPara confirmar:")
                    .append("\n/categoria ").append(result.movementCode()).append(", aceptar");
        }

        return response.append("\n\nPara elegir otra categoría:")
                .append("\n/categoria ").append(result.movementCode()).append(", elegir, [categoría]")
                .toString();
    }

    private String listCategories(IncomingMessageDTO incoming, String payload) {
        String[] parts = payload.split(",", 2);
        String parentName = parts.length == 2 ? parts[1].trim() : null;

        try {
            CategoryList categories = categorizationUseCase.listCategories(
                    incoming.channel(),
                    incoming.externalUserId(),
                    parentName
            );
            return formatCategoryList(categories);
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    private String formatCategoryList(CategoryList categories) {
        StringBuilder response = new StringBuilder();
        if (categories.parentName() == null) {
            response.append("Categorías de gasto disponibles:");
        } else {
            response.append("Opciones de ").append(categories.parentName()).append(":");
        }

        categories.categoryNames().forEach(name -> response.append("\n- ").append(name));

        if (categories.parentName() == null) {
            response.append("\n\nPara consultar sus opciones:")
                    .append("\n/categoria listar, [categoría]");
        } else {
            response.append("\n\nPara asignar una:")
                    .append("\n/categoria [código], elegir, ")
                    .append(categories.parentName())
                    .append(" > [opción]");
        }

        return response.toString();
    }

    private String commandPayload(String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        String[] parts = text.split("\\s+", 2);
        return parts.length == 2 ? parts[1].trim() : "";
    }

    private String invalidFormat() {
        return "Formato inválido. Usa /categoria ayuda para ver ejemplos.";
    }

    private String help() {
        return """
                Para resolver un gasto pendiente usa:

                /categoria M4K2Q, aceptar
                Confirma la categoría sugerida.

                /categoria M4K2Q, elegir, Salud > Consultas médicas
                Asigna una categoría manualmente.

                /categoria M4K2Q, sugerir, fue una consulta médica
                Pide otra sugerencia con más contexto.

                /categoria listar
                Consulta las categorías de gasto disponibles.

                /categoria listar, Deporte y nutrición
                Consulta las opciones de una categoría.
                """;
    }
}
