package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.*;
import com.quantummd.quantumledger.repository.MovementDraftRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MovementDraftService {
    private final MovementDraftRepository repository;
    public MovementDraftService(MovementDraftRepository repository) { this.repository = repository; }

    public MovementDraft save(MovementDraft draft) { return repository.save(draft); }
    public boolean existsCode(FinancialProfile profile, String code) { return repository.existsByFinancialProfileAndShortCode(profile, code); }
    public List<MovementDraft> listOpen(FinancialProfile profile) {
        return repository.findByFinancialProfileAndStatusOrderByCreatedAtAsc(profile, MovementDraftStatus.OPEN);
    }
    public MovementDraft findForUpdate(FinancialProfile profile, String code) {
        return repository.findForUpdate(profile, code)
                .orElseThrow(() -> new IllegalArgumentException("No encontré una captura pendiente con el código " + code + "."));
    }
    public void complete(MovementDraft draft, Movement movement) {
        draft.setCompletedMovement(movement); draft.setStatus(MovementDraftStatus.COMPLETED);
        draft.setCompletedAt(LocalDateTime.now()); repository.save(draft);
    }
    public void cancel(MovementDraft draft) { draft.setStatus(MovementDraftStatus.CANCELLED); repository.save(draft); }
    public void expire(MovementDraft draft) { draft.setStatus(MovementDraftStatus.EXPIRED); repository.save(draft); }
}
