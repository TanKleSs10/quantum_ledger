package com.quantummd.quantumledger.dto;

import java.math.BigDecimal;

public final class ProfileDTOs {
    private ProfileDTOs() {
    }

    public record ProfileResponse(
            String name,
            Integer periodStartDay,
            BigDecimal monthlyBudget,
            BigDecimal savingsFloor
    ) {
    }

    public record ProfileUpdate(
            String name,
            Integer periodStartDay,
            BigDecimal monthlyBudget,
            BigDecimal savingsFloor
    ) {
    }
}
