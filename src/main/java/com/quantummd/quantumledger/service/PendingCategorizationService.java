package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.MovementDTOs.CreatePendingCategorizationRequest;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.PendingCategorization;
import com.quantummd.quantumledger.entity.PendingCategorizationStatus;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.PendingCategorizationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class PendingCategorizationService {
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
        System.out.println("[PendingCategorizationService] pending categorization saved: movementId="
                + request.movement().getId());
        return savedPending;
    }

    @Transactional(readOnly = true)
    public PendingCategorization findOpen(UserChannelIdentity identity) {
        return pendingCategorizationRepository
                .findFirstByIdentityAndStatusOrderByCreatedAtDesc(identity, PendingCategorizationStatus.OPEN)
                .orElseThrow(() -> new IllegalArgumentException("No tienes gastos pendientes de categorizar."));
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
        System.out.println("[PendingCategorizationService] pending categorization suggestion updated: movementId="
                + pending.getMovement().getId());
        return pending;
    }

    @Transactional
    public PendingCategorization markResolved(PendingCategorization pending) {
        pending.setStatus(PendingCategorizationStatus.RESOLVED);
        pending.setResolvedAt(LocalDateTime.now());
        System.out.println("[PendingCategorizationService] pending categorization resolved: movementId="
                + pending.getMovement().getId());
        return pending;
    }
}
