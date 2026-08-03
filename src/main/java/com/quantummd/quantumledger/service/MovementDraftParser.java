package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.DraftDTOs.DraftCandidate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

@Component
public class MovementDraftParser {
    public Optional<DraftCandidate> parse(String rawText) {
        if (rawText == null || rawText.isBlank()) return Optional.empty();
        String[] parts = rawText.split(",", -1);
        try {
            if (parts.length == 1) {
                return candidate(null, parts[0], null, null, rawText);
            }
            if (parts.length == 2) {
                return candidate(null, parts[0], null, parts[1], rawText);
            }
            if (parts.length == 3 && looksLikeDate(parts[0])) {
                return candidate(parseDate(parts[0]), parts[1], null, parts[2], rawText);
            }
            if (parts.length == 3) {
                return candidate(null, parts[0], parts[1], parts[2], rawText);
            }
            if (parts.length == 4 && looksLikeDate(parts[0])) {
                return candidate(parseDate(parts[0]), parts[1], parts[2], parts[3], rawText);
            }
        } catch (NumberFormatException | DateTimeParseException ignored) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    private Optional<DraftCandidate> candidate(LocalDate date, String amountValue, String account,
                                                String description, String rawText) {
        String amountText = clean(amountValue);
        if (amountText == null) return Optional.empty();
        BigDecimal amount = new BigDecimal(amountText);
        if (amount.signum() <= 0) return Optional.empty();
        return Optional.of(new DraftCandidate(date, amount, clean(account), clean(description), rawText.trim()));
    }

    private boolean looksLikeDate(String value) { return value != null && value.trim().matches("\\d{4}-\\d{2}-\\d{2}"); }
    private LocalDate parseDate(String value) { return LocalDate.parse(value.trim()); }
    private String clean(String value) {
        if (value == null || value.trim().isEmpty()) return null;
        return value.trim();
    }
}
