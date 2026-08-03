package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.ImportDTOs.CreateImportBatchRequest;
import com.quantummd.quantumledger.dto.ImportDTOs.ImportLineData;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.MovementImportBatch;
import com.quantummd.quantumledger.entity.MovementImportBatchStatus;
import com.quantummd.quantumledger.entity.MovementImportLine;
import com.quantummd.quantumledger.entity.MovementImportLineStatus;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.repository.MovementImportBatchRepository;
import com.quantummd.quantumledger.repository.MovementImportLineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class MovementImportService {
    private final MovementImportBatchRepository batchRepository;
    private final MovementImportLineRepository lineRepository;

    public MovementImportService(
            MovementImportBatchRepository batchRepository,
            MovementImportLineRepository lineRepository
    ) {
        this.batchRepository = batchRepository;
        this.lineRepository = lineRepository;
    }

    @Transactional
    public MovementImportBatch create(CreateImportBatchRequest request) {
        MovementImportBatch batch = new MovementImportBatch();
        batch.setFinancialProfile(request.profile());
        batch.setOriginIdentity(request.identity());
        batch.setPublicCode(request.publicCode());
        batch.setContentHash(request.contentHash());
        batch.setStatus(MovementImportBatchStatus.PREVIEW);
        batch.setTotalLines(request.lines().size());
        batch.setValidLines((int) request.lines().stream().filter(this::isValid).count());
        batch.setInvalidLines(batch.getTotalLines() - batch.getValidLines());
        batch.setExpiresAt(request.expiresAt());
        batch = batchRepository.save(batch);

        for (ImportLineData data : request.lines()) {
            MovementImportLine line = new MovementImportLine();
            line.setImportBatch(batch);
            line.setLineNumber(data.lineNumber());
            line.setStatus(data.status());
            line.setMovementType(data.movementType());
            line.setSourceAccount(data.sourceAccount());
            line.setDestinationAccount(data.destinationAccount());
            line.setAmount(data.amount());
            line.setMovementDate(data.movementDate());
            line.setDescription(data.description());
            line.setRawInput(data.rawInput());
            line.setErrorCode(data.errorCode());
            lineRepository.save(line);
        }

        return batch;
    }

    @Transactional(readOnly = true)
    public Optional<MovementImportBatch> findRecentByHash(
            FinancialProfile profile,
            String contentHash,
            LocalDateTime createdAfter
    ) {
        return batchRepository.findFirstByFinancialProfileAndContentHashAndCreatedAtAfterOrderByCreatedAtDesc(
                profile,
                contentHash,
                createdAfter
        );
    }

    @Transactional(readOnly = true)
    public boolean existsByPublicCode(FinancialProfile profile, String publicCode) {
        return batchRepository.existsByFinancialProfileAndPublicCode(profile, publicCode);
    }

    @Transactional(readOnly = true)
    public List<MovementImportLine> listLines(MovementImportBatch batch) {
        return lineRepository.findByImportBatchOrderByLineNumberAsc(batch);
    }

    public MovementImportBatch findForUpdate(FinancialProfile profile, String publicCode) {
        return batchRepository.findForUpdate(profile, publicCode)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No encontré una importación con el código " + publicCode + "."
                ));
    }

    public void markImported(MovementImportLine line, Movement movement) {
        line.setMovement(movement);
        line.setStatus(MovementImportLineStatus.IMPORTED);
        lineRepository.save(line);
    }

    public void markCompleted(MovementImportBatch batch) {
        batch.setStatus(MovementImportBatchStatus.COMPLETED);
        batch.setConfirmedAt(LocalDateTime.now());
        batchRepository.save(batch);
    }

    public void markExpired(MovementImportBatch batch) {
        batch.setStatus(MovementImportBatchStatus.EXPIRED);
        batchRepository.save(batch);
    }

    private boolean isValid(ImportLineData line) {
        return line.status() == MovementImportLineStatus.VALID;
    }
}
