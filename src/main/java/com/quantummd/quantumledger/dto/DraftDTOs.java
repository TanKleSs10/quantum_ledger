package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.MovementDraft;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class DraftDTOs {
    private DraftDTOs() {}

    public record DraftCandidate(LocalDate date, BigDecimal amount, String accountAlias,
                                 String description, String rawInput) {}
    public record DraftResult(MovementDraft draft, List<String> missingFields, boolean completed) {}
}
