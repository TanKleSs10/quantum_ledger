package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementPurpose;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.entity.UserChannelIdentity;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class MovementDTOs {
    private MovementDTOs() {
    }

    public record ValidatedMovementInput(
            LocalDate date,
            BigDecimal amount,
            String account,
            String description
    ) {
    }

    public record CreateExpenseInput(
            Channel channel,
            String externalId,
            LocalDate movementDate,
            BigDecimal amount,
            String accountAlias,
            String description,
            String rawInput
    ) {
    }

    public record ValidatedTransferInput(
            LocalDate date,
            BigDecimal amount,
            String sourceAccount,
            String destinationAccount,
            String description
    ) {
    }

    public record CreateTransferInput(
            Channel channel,
            String externalId,
            LocalDate movementDate,
            BigDecimal amount,
            String sourceAccountAlias,
            String destinationAccountAlias,
            String description,
            String rawInput
    ) {
    }

    public record CreateMovementRequest(
            FinancialProfile financialProfile,
            UserChannelIdentity createdFromIdentity,
            String publicCode,
            Account sourceAccount,
            Account destinationAccount,
            Category category,
            CategorizationStatus categorizationStatus,
            MovementType movementType,
            BigDecimal amount,
            String description,
            String rawInput,
            LocalDate movementDate,
            MovementPurpose movementPurpose,
            boolean fixed,
            Channel channel
    ) {
    }

    public record MovementResult(
            Movement movement,
            Category suggestedCategory,
            String keyword,
            BigDecimal confidence,
            String categoryMessage
    ) {
    }

    public record CreatePendingCategorizationRequest(
            UserChannelIdentity identity,
            Movement movement,
            Category suggestedCategory,
            String originalDescription,
            String suggestedKeyword,
            BigDecimal confidence
    ) {
    }
}
