package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.MovementImportLineStatus;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.entity.UserChannelIdentity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ImportDTOs {
    private ImportDTOs() {
    }

    public record ImportLineData(
            int lineNumber,
            MovementImportLineStatus status,
            MovementType movementType,
            Account sourceAccount,
            Account destinationAccount,
            BigDecimal amount,
            LocalDate movementDate,
            String description,
            String rawInput,
            String errorCode
    ) {
    }

    public record CreateImportBatchRequest(
            FinancialProfile profile,
            UserChannelIdentity identity,
            String publicCode,
            String contentHash,
            LocalDateTime expiresAt,
            List<ImportLineData> lines
    ) {
    }

    public record ImportLineIssue(int lineNumber, String message) {
    }

    public record ImportPreviewResult(
            String publicCode,
            int totalLines,
            int validLines,
            int invalidLines,
            List<ImportLineIssue> issues,
            boolean repeated
    ) {
    }

    public record ImportConfirmationResult(
            String publicCode,
            int importedLines,
            int pendingCategories,
            int invalidLines,
            boolean alreadyConfirmed
    ) {
    }
}
