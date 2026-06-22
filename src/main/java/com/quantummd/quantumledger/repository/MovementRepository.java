package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Movement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovementRepository extends JpaRepository<Movement, Long> {
}
