package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.entity.MovementDraft;
import com.quantummd.quantumledger.entity.PendingCategorization;
import com.quantummd.quantumledger.usecase.MovementDraftUseCase;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PendingListCommand implements ChatCommand {
    private final MovementDraftUseCase useCase;
    public PendingListCommand(MovementDraftUseCase useCase) { this.useCase = useCase; }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        try {
            List<MovementDraft> drafts = useCase.listOpen(incoming.channel(), incoming.externalUserId());
            List<PendingCategorization> categorizations = useCase.listOpenCategorizations(
                    incoming.channel(), incoming.externalUserId());
            if (drafts.isEmpty() && categorizations.isEmpty()) return "No tienes movimientos pendientes.";
            StringBuilder response = new StringBuilder();
            if (!drafts.isEmpty()) response.append("Capturas incompletas:");
            for (MovementDraft draft : drafts) {
                String field = draft.getSourceAccount() == null ? "cuenta"
                        : draft.getDescription() == null ? "descripcion" : "monto";
                response.append("\n\n").append(PendingCommand.nextInstruction(draft, field));
            }
            if (!categorizations.isEmpty()) {
                if (!response.isEmpty()) response.append("\n\n");
                response.append("Categorías pendientes:");
                for (PendingCategorization pending : categorizations) {
                    response.append("\n\n")
                            .append(pending.getMovement().getPublicCode()).append(" - ")
                            .append(pending.getMovement().getDescription())
                            .append("\n/categoria ").append(pending.getMovement().getPublicCode())
                            .append(", elegir, [categoría]");
                }
            }
            return response.toString();
        } catch (RuntimeException exception) { return exception.getMessage(); }
    }
}
