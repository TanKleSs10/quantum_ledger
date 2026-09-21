package com.quantummd.quantumledger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.MovementDTOs.CreateMovementRequest;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementPurpose;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.repository.MovementRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class MovementService {
    private static final Logger log = LoggerFactory.getLogger(MovementService.class);
    private final MovementRepository movementRepository;

    public MovementService(MovementRepository movementRepository) {
        this.movementRepository = movementRepository;
    }

    @Transactional
    public Movement create(CreateMovementRequest request) {
        log.debug("event=movement_persist outcome=started profileId={} movementType={}",
                request.financialProfile().getId(), request.movementType());

        Movement movement = new Movement();
        movement.setFinancialProfile(request.financialProfile());
        movement.setCreatedFromIdentity(request.createdFromIdentity());
        movement.setPublicCode(requirePublicCode(request.publicCode()));
        movement.setSourceAccount(request.sourceAccount());
        movement.setDestinationAccount(request.destinationAccount());
        movement.setCategory(request.category());
        movement.setCategorizationStatus(requireCategorizationStatus(request.categorizationStatus()));
        movement.setMovementType(requireMovementType(request.movementType()));
        movement.setAmount(requirePositiveAmount(request.amount()));
        movement.setDescription(requireDescription(request.description()));
        movement.setRawInput(requireRawInput(request.rawInput()));
        movement.setMovementDate(request.movementDate() == null ? LocalDate.now() : request.movementDate());
        movement.setMovementPurpose(requireMovementPurpose(request.movementPurpose()));
        movement.setFixed(request.fixed());
        movement.setChannel(request.channel());

        Movement savedMovement = movementRepository.save(movement);
        log.info("event=movement_persist outcome=created movementId={} publicCode={} movementType={} categorizationStatus={}",
                savedMovement.getId(), savedMovement.getPublicCode(), savedMovement.getMovementType(),
                savedMovement.getCategorizationStatus());
        return savedMovement;
    }

    @Transactional(readOnly = true)
    public boolean existsByPublicCode(FinancialProfile profile, String publicCode) {
        return movementRepository.existsByFinancialProfileAndPublicCode(profile, publicCode);
    }

    @Transactional(readOnly = true)
    public Movement findByPublicCode(FinancialProfile profile, String publicCode) {
        String code = publicCode == null ? "" : publicCode.trim().toUpperCase(Locale.ROOT);
        return movementRepository.findByFinancialProfileAndPublicCode(profile, code)
                .orElseThrow(() -> new IllegalArgumentException("No encontré un movimiento con el código " + code + "."));
    }

    @Transactional
    public Movement save(Movement movement) { return movementRepository.save(movement); }

    @Transactional
    public Movement voidMovement(Movement movement) {
        movement.setStatus(com.quantummd.quantumledger.entity.MovementStatus.VOIDED);
        movement.setVoidedAt(LocalDateTime.now());
        return movementRepository.save(movement);
    }

    @Transactional
    public void confirmCategory(Movement movement, Category category) {
        if (movement == null || category == null) {
            throw new IllegalArgumentException("El movimiento y la categoría son obligatorios.");
        }

        movement.setCategory(category);
        movement.setCategorizationStatus(CategorizationStatus.CONFIRMED);
        Movement savedMovement = movementRepository.save(movement);
        log.info("event=movement_category outcome=confirmed movementId={} categoryId={}",
                savedMovement.getId(), category.getId());
    }

    private CategorizationStatus requireCategorizationStatus(CategorizationStatus categorizationStatus) {
        if (categorizationStatus == null) {
            throw new IllegalArgumentException("El estado de categorización es obligatorio.");
        }

        return categorizationStatus;
    }

    private MovementType requireMovementType(MovementType movementType) {
        if (movementType == null) {
            throw new IllegalArgumentException("El tipo de movimiento es obligatorio.");
        }

        return movementType;
    }

    private MovementPurpose requireMovementPurpose(MovementPurpose movementPurpose) {
        if (movementPurpose == null) {
            throw new IllegalArgumentException("El propósito del movimiento es obligatorio.");
        }

        return movementPurpose;
    }

    private BigDecimal requirePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor a cero.");
        }

        return amount;
    }

    private String requireDescription(String description) {
        String cleanedDescription = TextNormalizers.trimmedOriginal(description);
        if (cleanedDescription == null) {
            throw new IllegalArgumentException("La descripción es obligatoria.");
        }

        return cleanedDescription;
    }

    private String requireRawInput(String rawInput) {
        String cleanedRawInput = TextNormalizers.trimmedOriginal(rawInput);
        return cleanedRawInput == null ? "" : cleanedRawInput;
    }

    private String requirePublicCode(String publicCode) {
        String cleanedPublicCode = publicCode == null ? "" : publicCode.trim();
        if (cleanedPublicCode.length() != 5) {
            throw new IllegalArgumentException("El código público debe contener 5 caracteres.");
        }

        return cleanedPublicCode;
    }
}
