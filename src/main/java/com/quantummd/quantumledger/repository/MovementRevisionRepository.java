package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.MovementRevision;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovementRevisionRepository extends JpaRepository<MovementRevision, Long> {
}
