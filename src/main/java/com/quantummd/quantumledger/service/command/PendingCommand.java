package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.DraftDTOs.DraftResult;
import com.quantummd.quantumledger.entity.MovementDraft;
import com.quantummd.quantumledger.usecase.MovementDraftUseCase;
import org.springframework.stereotype.Component;

@Component
public class PendingCommand implements ChatCommand {
    private final MovementDraftUseCase useCase;
    public PendingCommand(MovementDraftUseCase useCase) { this.useCase = useCase; }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String payload = payload(incoming.rawText());
        if (payload.isBlank() || payload.equalsIgnoreCase("ayuda")) return help();
        String[] parts = payload.split(",", 3);
        if (parts.length == 2 && parts[1].trim().equalsIgnoreCase("cancelar")) {
            try {
                useCase.cancel(incoming.channel(), incoming.externalUserId(), parts[0]);
                return "Captura " + parts[0].trim().toUpperCase() + " cancelada.";
            } catch (RuntimeException exception) { return exception.getMessage(); }
        }
        if (parts.length != 3) return help();
        try {
            DraftResult result = useCase.update(incoming.channel(), incoming.externalUserId(),
                    parts[0], parts[1], parts[2]);
            if (result.completed()) {
                return "Movimiento registrado: " + result.draft().getCompletedMovement().getPublicCode()
                        + "\nCaptura " + result.draft().getShortCode() + " completada.";
            }
            return nextInstruction(result.draft(), result.missingFields().getFirst());
        } catch (RuntimeException exception) { return exception.getMessage(); }
    }

    public static String nextInstruction(MovementDraft draft, String field) {
        return "Captura guardada: " + draft.getShortCode()
                + "\nFalta: " + field
                + "\n\n/pendiente " + draft.getShortCode() + ", " + field + ", [valor]";
    }

    private String payload(String raw) {
        String[] parts = (raw == null ? "" : raw.trim()).split("\\s+", 2);
        return parts.length == 2 ? parts[1].trim() : "";
    }
    private String help() {
        return "Completa una captura con:\n/pendiente ABC12, cuenta, Nu"
                + "\n\nTambién puedes usar monto, descripción o fecha."
                + "\nPara cancelarla:\n/pendiente ABC12, cancelar";
    }
}
