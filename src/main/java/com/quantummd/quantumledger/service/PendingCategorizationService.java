package com.quantummd.quantumledger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.MovementDTOs.CreatePendingCategorizationRequest;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.PendingCategorization;
import com.quantummd.quantumledger.entity.PendingCategorizationStatus;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.PendingCategorizationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.List;

@Service
public class PendingCategorizationService {
    private static final Logger log = LoggerFactory.getLogger(PendingCategorizationService.class);
    private final PendingCategorizationRepository pendingCategorizationRepository;

    public PendingCategorizationService(PendingCategorizationRepository pendingCategorizationRepository) {
        this.pendingCategorizationRepository = pendingCategorizationRepository;
    }

    @Transactional
    public PendingCategorization create(CreatePendingCategorizationRequest request) {
        PendingCategorization pending = new PendingCategorization();
        pending.setIdentity(request.identity());
        pending.setMovement(request.movement());
        pending.setSuggestedCategory(request.suggestedCategory());
        pending.setOriginalDescription(request.originalDescription());
        pending.setSuggestedKeyword(request.suggestedKeyword());
        pending.setConfidence(request.confidence());

        PendingCategorization savedPending = pendingCategorizationRepository.save(pending);
        log.info("event=pending_categorization outcome=created movementId={}", request.movement().getId());
        return savedPending;
    }

    @Transactional(readOnly = true)
    public PendingCategorization findOpen(FinancialProfile profile, String movementCode) {
        String normalizedCode = movementCode == null
                ? ""
                : movementCode.trim().toUpperCase(Locale.ROOT);
        if (normalizedCode.isBlank()) {
            throw new IllegalArgumentException("El código del movimiento es obligatorio.");
        }

        return pendingCategorizationRepository
                .findFirstByMovement_FinancialProfileAndMovement_PublicCodeAndStatusOrderByCreatedAtDesc(
                        profile,
                        normalizedCode,
                        PendingCategorizationStatus.OPEN
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "No encontré una categorización pendiente con el código " + normalizedCode + "."
                ));
    }

    @Transactional(readOnly = true)
    public List<PendingCategorization> listOpen(FinancialProfile profile) {
        return pendingCategorizationRepository
                .findByMovement_FinancialProfileAndStatusOrderByCreatedAtAsc(
                        profile,
                        PendingCategorizationStatus.OPEN
                );
    }

    @Transactional
    public void cancelOpen(Movement movement) {
        List<PendingCategorization> pending = pendingCategorizationRepository
                .findByMovementAndStatus(movement, PendingCategorizationStatus.OPEN);
        pending.forEach(item -> item.setStatus(PendingCategorizationStatus.CANCELLED));
        pendingCategorizationRepository.saveAll(pending);
    }

    @Transactional
    public PendingCategorization reopenForDescription(
            UserChannelIdentity identity,
            Movement movement,
            String description
    ) {
        PendingCategorization pending = pendingCategorizationRepository
                .findFirstByMovementOrderByCreatedAtDesc(movement)
                .orElseGet(PendingCategorization::new);
        pending.setIdentity(identity);
        pending.setMovement(movement);
        pending.setSuggestedCategory(null);
        pending.setOriginalDescription(description);
        pending.setSuggestedKeyword(null);
        pending.setConfidence(BigDecimal.ZERO);
        pending.setStatus(PendingCategorizationStatus.OPEN);
        pending.setResolvedByUser(null);
        pending.setResolvedFromIdentity(null);
        pending.setResolvedAt(null);
        return pendingCategorizationRepository.save(pending);
    }

    @Transactional
    public PendingCategorization updateSuggestion(
            PendingCategorization pending,
            Category suggestedCategory,
            String originalDescription,
            String suggestedKeyword,
            BigDecimal confidence
    ) {
        pending.setOriginalDescription(originalDescription);
        pending.setSuggestedCategory(suggestedCategory);
        pending.setSuggestedKeyword(suggestedKeyword);
        pending.setConfidence(confidence);
        PendingCategorization updatedPending = pendingCategorizationRepository.save(pending);
        log.info("event=pending_categorization outcome=suggestion_updated movementId={}",
                pending.getMovement().getId());
        return updatedPending;
    }

    @Transactional
    public PendingCategorization markResolved(
            PendingCategorization pending,
            User resolvedByUser,
            UserChannelIdentity resolvedFromIdentity
    ) {
        pending.setStatus(PendingCategorizationStatus.RESOLVED);
        pending.setResolvedByUser(resolvedByUser);
        pending.setResolvedFromIdentity(resolvedFromIdentity);
        pending.setResolvedAt(LocalDateTime.now());
        PendingCategorization resolvedPending = pendingCategorizationRepository.save(pending);
        log.info("event=pending_categorization outcome=resolved movementId={}",
                pending.getMovement().getId());
        return resolvedPending;
    }
}
