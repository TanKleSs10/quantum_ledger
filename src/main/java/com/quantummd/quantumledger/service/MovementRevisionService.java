package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.*;
import com.quantummd.quantumledger.repository.MovementRevisionRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class MovementRevisionService {
    private final MovementRevisionRepository repository;
    public MovementRevisionService(MovementRevisionRepository repository) { this.repository = repository; }

    public MovementRevision record(Movement movement, UserChannelIdentity identity,
                                   MovementRevisionType type, String reason) {
        MovementRevision revision = new MovementRevision();
        revision.setMovement(movement); revision.setChangedByUser(identity.getUser());
        revision.setChangedFromIdentity(identity); revision.setMovementVersion(movement.getVersion());
        revision.setChangeType(type); revision.setReason(reason); revision.setSnapshot(snapshot(movement));
        return repository.save(revision);
    }

    private Map<String, Object> snapshot(Movement movement) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("publicCode", movement.getPublicCode());
        value.put("status", movement.getStatus().name());
        value.put("movementType", movement.getMovementType().name());
        value.put("amount", movement.getAmount().toPlainString());
        value.put("description", movement.getDescription());
        value.put("movementDate", movement.getMovementDate().toString());
        value.put("sourceAccountId", id(movement.getSourceAccount()));
        value.put("destinationAccountId", id(movement.getDestinationAccount()));
        value.put("categoryId", id(movement.getCategory()));
        value.put("categorizationStatus", movement.getCategorizationStatus().name());
        return value;
    }

    private Long id(Object entity) {
        if (entity instanceof Account account) return account.getId();
        if (entity instanceof Category category) return category.getId();
        return null;
    }
}
