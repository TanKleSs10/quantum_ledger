package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementStatus;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.entity.FinancialProfile;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MovementRepository extends JpaRepository<Movement, Long> {
    @Deprecated
    List<Movement> findByFinancialProfileAndMovementTypeAndMovementDateBetweenOrderByMovementDateDescCreatedAtDesc(
            FinancialProfile financialProfile,
            MovementType movementType,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"sourceAccount", "destinationAccount", "category"})
    List<Movement> findByFinancialProfileAndStatusAndMovementDateBetweenOrderByMovementDateDescCreatedAtDesc(
            FinancialProfile financialProfile,
            MovementStatus status,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"sourceAccount", "destinationAccount", "category"})
    List<Movement> findByFinancialProfileAndMovementTypeAndStatusAndMovementDateBetweenOrderByMovementDateDescCreatedAtDesc(
            FinancialProfile financialProfile,
            MovementType movementType,
            MovementStatus status,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"sourceAccount", "destinationAccount", "category"})
    Optional<Movement> findByFinancialProfileAndPublicCode(
            FinancialProfile financialProfile,
            String publicCode
    );

    boolean existsByFinancialProfileAndPublicCode(
            FinancialProfile financialProfile,
            String publicCode
    );
}
