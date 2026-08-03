package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.Movement;

public final class CorrectionDTOs {
    private CorrectionDTOs() {}
    public record MovementCorrectionResult(Movement movement, String changedField) {}
}
