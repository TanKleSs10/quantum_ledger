package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.entity.FinancialProfile;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface MovementRepository extends JpaRepository<Movement, Long> {
    List<Movement> findByFinancialProfileAndMovementTypeAndMovementDateBetweenOrderByMovementDateDescCreatedAtDesc(
            FinancialProfile financialProfile,
            MovementType movementType,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    );
}
