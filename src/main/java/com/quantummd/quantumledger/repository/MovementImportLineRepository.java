package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.MovementImportBatch;
import com.quantummd.quantumledger.entity.MovementImportLine;
import com.quantummd.quantumledger.entity.MovementImportLineStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovementImportLineRepository extends JpaRepository<MovementImportLine, Long> {
    @EntityGraph(attributePaths = {"sourceAccount", "destinationAccount", "movement"})
    List<MovementImportLine> findByImportBatchOrderByLineNumberAsc(MovementImportBatch importBatch);

    @EntityGraph(attributePaths = {"sourceAccount", "destinationAccount", "movement"})
    List<MovementImportLine> findByImportBatchAndStatusOrderByLineNumberAsc(
            MovementImportBatch importBatch,
            MovementImportLineStatus status
    );
}
