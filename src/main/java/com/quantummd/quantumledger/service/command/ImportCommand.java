package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.ImportDTOs.ImportConfirmationResult;
import com.quantummd.quantumledger.usecase.MovementImportUseCase;
import org.springframework.stereotype.Component;

@Component
public class ImportCommand implements ChatCommand {
    private final MovementImportUseCase importUseCase;

    public ImportCommand(MovementImportUseCase importUseCase) {
        this.importUseCase = importUseCase;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String payload = commandPayload(incoming.rawText());
        if (payload.isBlank() || payload.equalsIgnoreCase("ayuda")) {
            return help();
        }

        String[] parts = payload.split(",", 2);
        if (parts.length != 2 || !parts[1].trim().equalsIgnoreCase("confirmar")) {
            return "Formato inválido. Usa: /importar ABC12, confirmar";
        }

        try {
            ImportConfirmationResult result = importUseCase.confirm(
                    incoming.channel(), incoming.externalUserId(), parts[0]
            );
            return formatResult(result);
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    private String formatResult(ImportConfirmationResult result) {
        StringBuilder response = new StringBuilder(result.alreadyConfirmed()
                ? "Esta importación ya había sido confirmada."
                : "Importación completada.");
        response.append("\nCódigo: ").append(result.publicCode())
                .append("\nMovimientos creados: ").append(result.importedLines())
                .append("\nCategorías pendientes: ").append(result.pendingCategories())
                .append("\nLíneas rechazadas: ").append(result.invalidLines());
        return response.toString();
    }

    private String commandPayload(String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        String[] parts = text.split("\\s+", 2);
        return parts.length == 2 ? parts[1].trim() : "";
    }

    private String help() {
        return """
                Envía dos o más movimientos, uno por línea, para crear una vista previa.

                Después confirma con:
                /importar ABC12, confirmar
                """;
    }
}
