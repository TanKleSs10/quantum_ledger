package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.MovementImportBatch;
import com.quantummd.quantumledger.entity.MovementImportBatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface MovementImportBatchRepository extends JpaRepository<MovementImportBatch, Long> {
    Optional<MovementImportBatch> findByFinancialProfileAndPublicCode(
            FinancialProfile financialProfile,
            String publicCode
    );

    Optional<MovementImportBatch> findByFinancialProfileAndPublicCodeAndStatus(
            FinancialProfile financialProfile,
            String publicCode,
            MovementImportBatchStatus status
    );

    Optional<MovementImportBatch> findByFinancialProfileAndIdempotencyKey(
            FinancialProfile financialProfile,
            String idempotencyKey
    );

    Optional<MovementImportBatch>
    findFirstByFinancialProfileAndContentHashAndCreatedAtAfterOrderByCreatedAtDesc(
            FinancialProfile financialProfile,
            String contentHash,
            LocalDateTime createdAfter
    );

    boolean existsByFinancialProfileAndPublicCode(
            FinancialProfile financialProfile,
            String publicCode
    );
}
