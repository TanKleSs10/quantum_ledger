package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.MovementImportBatch;
import com.quantummd.quantumledger.entity.MovementImportBatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select b
            from MovementImportBatch b
            where b.financialProfile = :profile
            and b.publicCode = :publicCode
            """)
    Optional<MovementImportBatch> findForUpdate(
            @Param("profile") FinancialProfile profile,
            @Param("publicCode") String publicCode
    );
}
