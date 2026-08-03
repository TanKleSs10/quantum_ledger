package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.CorrectionDTOs.MovementCorrectionResult;
import com.quantummd.quantumledger.usecase.MovementCorrectionUseCase;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class MovementCommand implements ChatCommand {
    private final MovementCorrectionUseCase useCase;
    public MovementCommand(MovementCorrectionUseCase useCase) { this.useCase = useCase; }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String payload = payload(incoming.rawText());
        if (payload.isBlank() || payload.equalsIgnoreCase("ayuda")) return help();
        String[] parts = payload.split(",", 3);
        if (parts.length != 3) return help();
        String action = parts[1].trim().toLowerCase(Locale.ROOT);
        try {
            MovementCorrectionResult result = action.equals("anular")
                    ? useCase.voidMovement(incoming.channel(), incoming.externalUserId(), parts[0], parts[2])
                    : useCase.update(incoming.channel(), incoming.externalUserId(), parts[0], parts[1], parts[2]);
            if (action.equals("anular")) {
                return "Movimiento " + result.movement().getPublicCode() + " anulado."
                        + "\nSe conservó su historial de auditoría.";
            }
            return "Movimiento " + result.movement().getPublicCode() + " actualizado."
                    + "\nCampo: " + result.changedField();
        } catch (RuntimeException exception) {
            return exception.getMessage();
        }
    }

    private String payload(String rawText) {
        String[] parts = (rawText == null ? "" : rawText.trim()).split("\\s+", 2);
        return parts.length == 2 ? parts[1].trim() : "";
    }

    private String help() {
        return """
                Corrige un movimiento con:
                /movimiento ABC12, monto, 180
                /movimiento ABC12, cuenta, Efectivo
                /movimiento ABC12, fecha, 2026-07-18
                /movimiento ABC12, descripcion, boletos y palomitas
                /movimiento ABC12, categoria, Entretenimiento > Cine

                Para una transferencia usa origen o destino.
                Para anular:
                /movimiento ABC12, anular, registro duplicado
                """;
    }
}
