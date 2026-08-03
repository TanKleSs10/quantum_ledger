package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateExpenseInput;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateTransferInput;
import com.quantummd.quantumledger.dto.MovementDTOs.MovementResult;
import com.quantummd.quantumledger.dto.MovementDTOs.ValidatedTransferInput;
import com.quantummd.quantumledger.dto.MovementDTOs.ValidatedMovementInput;
import com.quantummd.quantumledger.dto.DraftDTOs.DraftCandidate;
import com.quantummd.quantumledger.dto.DraftDTOs.DraftResult;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.usecase.CreateMovementUseCase;
import com.quantummd.quantumledger.usecase.CreateTransferUseCase;
import com.quantummd.quantumledger.usecase.MovementDraftUseCase;
import com.quantummd.quantumledger.service.command.PendingCommand;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeParseException;

@Service
public class MovementInputService {
    private final CreateMovementUseCase createMovementUseCase;
    private final CreateTransferUseCase createTransferUseCase;
    private final MovementInputParser parser;
    private final MovementDraftParser draftParser;
    private final MovementDraftUseCase draftUseCase;

    public MovementInputService(
            CreateMovementUseCase createMovementUseCase,
            CreateTransferUseCase createTransferUseCase,
            MovementInputParser parser,
            MovementDraftParser draftParser,
            MovementDraftUseCase draftUseCase
    ) {
        this.createMovementUseCase = createMovementUseCase;
        this.createTransferUseCase = createTransferUseCase;
        this.parser = parser;
        this.draftParser = draftParser;
        this.draftUseCase = draftUseCase;
    }

    public String handle(IncomingMessageDTO in) {
        if (parser.looksLikeTransfer(in.rawText())) {
            System.out.println("[MovementInputService] transfer detected. Parsing input.");
            return createTransfer(in);
        }

        if (parser.looksLikeMovement(in.rawText())) {
            System.out.println("[MovementInputService] movement detected. Parsing input.");
            return createMovement(in);
        }

        var candidate = draftParser.parse(in.rawText());
        if (candidate.isPresent()) {
            return createDraft(in, candidate.get());
        }

        System.out.println("[MovementInputService] text does not match movement format.");
        return movementHelp();
    }

    private String createDraft(IncomingMessageDTO in, DraftCandidate candidate) {
        try {
            DraftResult result = draftUseCase.create(in.channel(), in.externalUserId(), candidate);
            return "Entendí los datos disponibles y guardé una captura incompleta.\n\n"
                    + PendingCommand.nextInstruction(result.draft(), result.missingFields().getFirst());
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    private String createMovement(IncomingMessageDTO in) {
        try {
            ValidatedMovementInput movementInput = parser.parseMovement(in.rawText());

            System.out.println("[MovementInputService] movement parsed: date="
                    + movementInput.date()
                    + ", amount=" + movementInput.amount()
                    + ", account='" + movementInput.account() + "'"
                    + ", description='" + movementInput.description() + "'");

            MovementResult result = createMovementUseCase.createExpense(new CreateExpenseInput(
                    in.channel(),
                    in.externalUserId(),
                    movementInput.date(),
                    movementInput.amount(),
                    movementInput.account(),
                    movementInput.description(),
                    in.rawText()
            ));

            return formatMovementResult(result);
        } catch (NumberFormatException exception) {
            return "El monto debe ser un número mayor a cero. Ejemplo: 108, Nu, boletos de cine";
        } catch (DateTimeParseException exception) {
            return "La fecha debe usar formato yyyy-mm-dd. Ejemplo: 2026-07-18, 108, Nu, boletos de cine";
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    private String createTransfer(IncomingMessageDTO in) {
        try {
            ValidatedTransferInput transferInput = parser.parseTransfer(in.rawText());
            Movement movement = createTransferUseCase.createTransfer(new CreateTransferInput(
                    in.channel(),
                    in.externalUserId(),
                    transferInput.date(),
                    transferInput.amount(),
                    transferInput.sourceAccount(),
                    transferInput.destinationAccount(),
                    transferInput.description(),
                    in.rawText()
            ));

            return "Transferencia registrada: " + movement.getPublicCode()
                    + "\nMonto: $" + movement.getAmount().stripTrailingZeros().toPlainString()
                    + "\nDe: " + movement.getSourceAccount().getAlias()
                    + "\nA: " + movement.getDestinationAccount().getAlias()
                    + "\nDescripción: " + movement.getDescription();
        } catch (NumberFormatException exception) {
            return "El monto debe ser un número mayor a cero. Ejemplo: 500, BBVA -> Efectivo, retiro";
        } catch (DateTimeParseException exception) {
            return "La fecha debe usar formato yyyy-mm-dd. Ejemplo: 2026-07-18, 500, BBVA -> Efectivo, retiro";
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    private String formatMovementResult(MovementResult result) {
        String publicCode = result.movement().getPublicCode();
        StringBuilder response = new StringBuilder("Movimiento registrado: ")
                .append(publicCode)
                .append("\nMonto: $")
                .append(result.movement().getAmount().stripTrailingZeros().toPlainString())
                .append("\nDescripción: ")
                .append(result.movement().getDescription());

        if (result.movement().getCategorizationStatus() == CategorizationStatus.CONFIRMED) {
            return response.append("\nCategoría: ")
                    .append(result.movement().getCategory().getName())
                    .toString();
        }

        response.append("\nCategoría: pendiente");
        if (result.categoryMessage() != null && !result.categoryMessage().isBlank()) {
            response.append("\n").append(result.categoryMessage());
        }

        if (result.suggestedCategory() != null) {
            response.append("\n\nPara confirmar:")
                    .append("\n/categoria ").append(publicCode).append(", aceptar");
        }

        return response.append("\n\nPara elegir otra categoría:")
                .append("\n/categoria ").append(publicCode).append(", elegir, [categoría]")
                .toString();
    }

    private String movementHelp() {
        return """
                Para registrar un movimiento escribe:
                108, Nu, boletos de cine

                O con fecha:
                2026-07-18, 108, Nu, boletos de cine

                Para registrar una transferencia:
                500, BBVA -> Efectivo, retiro

                O con fecha:
                2026-07-18, 1200, BBVA -> Nu TDC, pago de tarjeta
                """;
    }

}
