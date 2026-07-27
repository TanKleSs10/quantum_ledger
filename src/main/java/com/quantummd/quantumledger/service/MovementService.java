package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.MovementDTOs.CreateMovementRequest;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementPurpose;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.repository.MovementRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class MovementService {
    private final MovementRepository movementRepository;

    public MovementService(MovementRepository movementRepository) {
        this.movementRepository = movementRepository;
    }

    @Transactional
    public Movement create(CreateMovementRequest request) {
        System.out.println("[MovementService] creating movement: profileId="
                + request.financialProfile().getId()
                + ", amount=" + request.amount()
                + ", movementType=" + request.movementType());

        Movement movement = new Movement();
        movement.setFinancialProfile(request.financialProfile());
        movement.setAccount(request.account());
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
        System.out.println("[MovementService] movement saved: movementId="
                + savedMovement.getId()
                + ", categorizationStatus=" + savedMovement.getCategorizationStatus());
        return savedMovement;
    }

    @Transactional
    public Movement confirmCategory(Movement movement, Category category) {
        if (movement == null || category == null) {
            throw new IllegalArgumentException("El movimiento y la categoría son obligatorios.");
        }

        movement.setCategory(category);
        movement.setCategorizationStatus(CategorizationStatus.CONFIRMED);
        Movement savedMovement = movementRepository.save(movement);
        System.out.println("[MovementService] movement category confirmed: movementId="
                + savedMovement.getId()
                + ", categoryId=" + category.getId());
        return savedMovement;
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
}
