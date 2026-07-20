package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.MovementDTOs.ValidatedMovementInput;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

@Service
public class MovementInputService {
    private static final Pattern MOVEMENT_WITHOUT_DATE = Pattern.compile(
            "^\\s*\\d+(?:\\.\\d{1,2})?\\s*,\\s*[^,]+\\s*,\\s*.+\\s*$"
    );
    private static final Pattern MOVEMENT_WITH_DATE = Pattern.compile(
            "^\\s*\\d{4}-\\d{2}-\\d{2}\\s*,\\s*\\d+(?:\\.\\d{1,2})?\\s*,\\s*[^,]+\\s*,\\s*.+\\s*$"
    );

    public String handle(IncomingMessageDTO in) {
        if (looksLikeMovement(in.rawText())) {
            System.out.println("[MovementInputService] movement detected. Parsing input.");
            return createMovement(in);
        }

        System.out.println("[MovementInputService] text does not match movement format.");
        return movementHelp();
    }

    private String createMovement(IncomingMessageDTO in) {
        try {
            ValidatedMovementInput movementInput = validateMovementInput(in.rawText());

            System.out.println("[MovementInputService] movement parsed: date="
                    + movementInput.date()
                    + ", amount=" + movementInput.amount()
                    + ", account='" + movementInput.account() + "'"
                    + ", description='" + movementInput.description() + "'");



            return "pendiente";
        } catch (NumberFormatException exception) {
            return "El monto debe ser un número mayor a cero. Ejemplo: 108, Nu, boletos de cine";
        } catch (DateTimeParseException exception) {
            return "La fecha debe usar formato yyyy-mm-dd. Ejemplo: 2026-07-18, 108, Nu, boletos de cine";
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    private ValidatedMovementInput validateMovementInput(String rawText) {
        String[] parts = rawText.split(",", -1);

        if (parts.length == 3) {
            return new ValidatedMovementInput(
                    LocalDate.now(),
                    parseAmount(parts[0]),
                    cleanRequired(parts[1], "El método de pago es obligatorio."),
                    cleanRequired(parts[2], "La descripción es obligatoria.")
            );
        }

        if (parts.length == 4) {
            return new ValidatedMovementInput(
                    LocalDate.parse(cleanRequired(parts[0], "La fecha es obligatoria.")),
                    parseAmount(parts[1]),
                    cleanRequired(parts[2], "El método de pago es obligatorio."),
                    cleanRequired(parts[3], "La descripción es obligatoria.")
            );
        }

        throw new IllegalArgumentException(movementHelp());
    }

    private BigDecimal parseAmount(String rawAmount) {
        BigDecimal amount = new BigDecimal(cleanRequired(rawAmount, "El monto es obligatorio."));
        if (amount.signum() <= 0) {
            throw new NumberFormatException("Amount must be positive.");
        }

        return amount;
    }

    private String cleanRequired(String value, String message) {
        String cleaned = value == null ? "" : value.trim();
        if (cleaned.isBlank()) {
            throw new IllegalArgumentException(message);
        }

        return cleaned;
    }

    private String movementHelp() {
        return """
                Para registrar un movimiento escribe:
                108, Nu, boletos de cine

                O con fecha:
                2026-07-18, 108, Nu, boletos de cine
                """;
    }

    private boolean looksLikeMovement(String text) {
        if (text == null) {
            return false;
        }

        return MOVEMENT_WITHOUT_DATE.matcher(text).matches() || MOVEMENT_WITH_DATE.matcher(text).matches();
    }

}
