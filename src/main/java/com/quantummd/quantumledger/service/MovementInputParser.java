package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.MovementDTOs.ValidatedMovementInput;
import com.quantummd.quantumledger.dto.MovementDTOs.ValidatedTransferInput;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Pattern;

@Component
public class MovementInputParser {
    private static final Pattern MOVEMENT_WITHOUT_DATE = Pattern.compile(
            "^\\s*\\d+(?:\\.\\d{1,2})?\\s*,\\s*[^,]+\\s*,\\s*.+\\s*$"
    );
    private static final Pattern MOVEMENT_WITH_DATE = Pattern.compile(
            "^\\s*\\d{4}-\\d{2}-\\d{2}\\s*,\\s*\\d+(?:\\.\\d{1,2})?\\s*,\\s*[^,]+\\s*,\\s*.+\\s*$"
    );

    public boolean looksLikeMovement(String text) {
        return text != null && (MOVEMENT_WITHOUT_DATE.matcher(text).matches()
                || MOVEMENT_WITH_DATE.matcher(text).matches());
    }

    public boolean looksLikeTransfer(String text) {
        if (text == null) {
            return false;
        }

        String[] parts = text.split(",", -1);
        return (parts.length == 3 && parts[1].contains("->"))
                || (parts.length == 4 && parts[2].contains("->"));
    }

    public ValidatedMovementInput parseMovement(String rawText) {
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
        throw new IllegalArgumentException("Formato de movimiento inválido.");
    }

    public ValidatedTransferInput parseTransfer(String rawText) {
        String[] parts = rawText.split(",", -1);
        if (parts.length == 3) {
            String[] accounts = parseTransferAccounts(parts[1]);
            return new ValidatedTransferInput(
                    LocalDate.now(),
                    parseAmount(parts[0]),
                    accounts[0],
                    accounts[1],
                    cleanRequired(parts[2], "La descripción es obligatoria.")
            );
        }
        if (parts.length == 4) {
            String[] accounts = parseTransferAccounts(parts[2]);
            return new ValidatedTransferInput(
                    LocalDate.parse(cleanRequired(parts[0], "La fecha es obligatoria.")),
                    parseAmount(parts[1]),
                    accounts[0],
                    accounts[1],
                    cleanRequired(parts[3], "La descripción es obligatoria.")
            );
        }
        throw new IllegalArgumentException("Formato de transferencia inválido.");
    }

    private String[] parseTransferAccounts(String rawAccounts) {
        String[] accounts = rawAccounts.split("\\s*->\\s*", -1);
        if (accounts.length != 2) {
            throw new IllegalArgumentException("Indica una cuenta origen y una cuenta destino separadas por ->.");
        }
        return new String[]{
                cleanRequired(accounts[0], "La cuenta origen es obligatoria."),
                cleanRequired(accounts[1], "La cuenta destino es obligatoria.")
        };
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
}
