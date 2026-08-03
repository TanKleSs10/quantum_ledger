package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.MovementDraft;
import com.quantummd.quantumledger.entity.MovementDraftStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MovementDraftRepository extends JpaRepository<MovementDraft, Long> {
    boolean existsByFinancialProfileAndShortCode(FinancialProfile profile, String shortCode);
    List<MovementDraft> findByFinancialProfileAndStatusOrderByCreatedAtAsc(FinancialProfile profile, MovementDraftStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from MovementDraft d where d.financialProfile = :profile and d.shortCode = :code")
    Optional<MovementDraft> findForUpdate(@Param("profile") FinancialProfile profile, @Param("code") String code);
}
