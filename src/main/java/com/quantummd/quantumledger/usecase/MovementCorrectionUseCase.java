package com.quantummd.quantumledger.usecase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryResolution;
import com.quantummd.quantumledger.dto.CorrectionDTOs.MovementCorrectionResult;
import com.quantummd.quantumledger.entity.*;
import com.quantummd.quantumledger.service.*;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
public class MovementCorrectionUseCase {
    private static final Logger log = LoggerFactory.getLogger(MovementCorrectionUseCase.class);
    private final FinancialAccessGuard accessGuard;
    private final MovementService movementService;
    private final MovementRevisionService revisionService;
    private final AccountService accountService;
    private final CategoryService categoryService;
    private final ResolveCategoryUseCase resolveCategoryUseCase;
    private final PendingCategorizationService pendingService;

    public MovementCorrectionUseCase(FinancialAccessGuard accessGuard, MovementService movementService,
                                     MovementRevisionService revisionService, AccountService accountService,
                                     CategoryService categoryService, ResolveCategoryUseCase resolveCategoryUseCase,
                                     PendingCategorizationService pendingService) {
        this.accessGuard = accessGuard; this.movementService = movementService; this.revisionService = revisionService;
        this.accountService = accountService; this.categoryService = categoryService;
        this.resolveCategoryUseCase = resolveCategoryUseCase; this.pendingService = pendingService;
    }

    @Transactional
    public MovementCorrectionResult update(Channel channel, String externalId, String code,
                                           String field, String value) {
        AuthorizedFinancialContext context = accessGuard.requireAuthorizedProfile(channel, externalId);
        Movement movement = requireActive(context, code);
        String normalizedField = field == null ? "" : field.trim().toLowerCase(Locale.ROOT);
        revisionService.record(movement, context.identity(), MovementRevisionType.UPDATE,
                "Corrección de " + normalizedField);
        applyChange(context, movement, normalizedField, value);
        Movement saved = movementService.save(movement);
        log.info("event=movement_updated outcome=success code={} field={} version={}",
                saved.getPublicCode(), normalizedField, saved.getVersion());
        return new MovementCorrectionResult(saved, normalizedField);
    }

    @Transactional
    public MovementCorrectionResult voidMovement(Channel channel, String externalId, String code, String reason) {
        AuthorizedFinancialContext context = accessGuard.requireAuthorizedProfile(channel, externalId);
        Movement movement = requireActive(context, code);
        String cleanReason = TextNormalizers.trimmedOriginal(reason);
        if (cleanReason == null) throw new IllegalArgumentException("Indica el motivo de la anulación.");
        revisionService.record(movement, context.identity(), MovementRevisionType.VOID, cleanReason);
        pendingService.cancelOpen(movement);
        Movement saved = movementService.voidMovement(movement);
        log.info("event=movement_voided outcome=success code={}", saved.getPublicCode());
        return new MovementCorrectionResult(saved, "anular");
    }

    private Movement requireActive(AuthorizedFinancialContext context, String code) {
        Movement movement = movementService.findByPublicCode(context.profile(), code);
        if (movement.getStatus() != MovementStatus.ACTIVE) throw new IllegalArgumentException("El movimiento ya está anulado.");
        return movement;
    }

    private void applyChange(AuthorizedFinancialContext context, Movement movement, String field, String rawValue) {
        String value = rawValue == null ? "" : rawValue.trim();
        switch (field) {
            case "monto" -> movement.setAmount(parseAmount(value));
            case "fecha" -> movement.setMovementDate(parseDate(value));
            case "descripcion", "descripción" -> updateDescription(context, movement, value);
            case "categoria", "categoría" -> updateCategory(context, movement, value);
            case "cuenta" -> updateAccount(context, movement, value);
            case "origen" -> updateTransferAccount(context, movement, value, true);
            case "destino" -> updateTransferAccount(context, movement, value, false);
            default -> throw new IllegalArgumentException(
                    "Campo inválido. Usa monto, fecha, descripción, categoría, cuenta, origen o destino.");
        }
    }

    private void updateDescription(AuthorizedFinancialContext context, Movement movement, String value) {
        String description = TextNormalizers.trimmedOriginal(value);
        if (description == null) throw new IllegalArgumentException("La descripción es obligatoria.");
        movement.setDescription(description);
        if (movement.getMovementType() == MovementType.TRANSFER) return;
        pendingService.cancelOpen(movement);
        Optional<CategoryResolution> resolution = resolveCategoryUseCase.resolveByKeyword(context.profile(), description);
        movement.setCategory(resolution.map(CategoryResolution::category).orElse(null));
        movement.setCategorizationStatus(resolution.isPresent()
                ? CategorizationStatus.CONFIRMED : CategorizationStatus.PENDING);
        if (resolution.isEmpty()) pendingService.reopenForDescription(
                context.identity(), movement, description);
    }

    private void updateCategory(AuthorizedFinancialContext context, Movement movement, String value) {
        if (movement.getMovementType() == MovementType.TRANSFER)
            throw new IllegalArgumentException("Las transferencias no tienen categoría.");
        CategoryType type = movement.getMovementType() == MovementType.INCOME ? CategoryType.INCOME : CategoryType.EXPENSE;
        movement.setCategory(findCategory(context.profile(), type, value, movement.getPublicCode()));
        movement.setCategorizationStatus(CategorizationStatus.CONFIRMED);
        pendingService.cancelOpen(movement);
    }

    private Category findCategory(
            FinancialProfile profile,
            CategoryType type,
            String reference,
            String movementCode
    ) {
        String[] path = reference.split("\\s*>\\s*", 2);
        String parent = path.length == 2 ? TextNormalizers.matchingKeyword(path[0]) : null;
        String name = TextNormalizers.matchingKeyword(path[path.length - 1]);
        List<Category> available = categoryService.findAvailableByName(profile, type, name);
        List<Category> matches = available.stream()
                .filter(category -> parent == null || category.getParent() != null
                        && category.getParent().getNormalizedName().equals(parent)).toList();
        if (matches.isEmpty()) {
            if (available.size() == 1 && available.getFirst().getParent() != null) {
                Category category = available.getFirst();
                String correctPath = category.getParent().getName() + " > " + category.getName();
                throw new IllegalArgumentException(
                        "Esa categoría pertenece a " + category.getParent().getName() + ". Usa:\n"
                                + "/movimiento " + movementCode + ", categoria, " + correctPath
                );
            }
            throw new IllegalArgumentException("No encontré esa categoría. Usa /categoria listar.");
        }
        if (matches.size() > 1) throw new IllegalArgumentException("Usa el formato Grupo > Categoría para evitar ambigüedad.");
        return matches.getFirst();
    }

    private void updateAccount(AuthorizedFinancialContext context, Movement movement, String alias) {
        Account account = requireAccount(context.profile(), alias);
        if (movement.getMovementType() == MovementType.EXPENSE) movement.setSourceAccount(account);
        else if (movement.getMovementType() == MovementType.INCOME) movement.setDestinationAccount(account);
        else throw new IllegalArgumentException("En transferencias usa origen o destino.");
    }

    private void updateTransferAccount(AuthorizedFinancialContext context, Movement movement, String alias, boolean source) {
        if (movement.getMovementType() != MovementType.TRANSFER)
            throw new IllegalArgumentException("Origen y destino solo aplican a transferencias.");
        Account account = requireAccount(context.profile(), alias);
        Account other = source ? movement.getDestinationAccount() : movement.getSourceAccount();
        if (other != null && other.getId().equals(account.getId()))
            throw new IllegalArgumentException("La cuenta origen y destino deben ser diferentes.");
        if (source) movement.setSourceAccount(account); else movement.setDestinationAccount(account);
    }

    private Account requireAccount(FinancialProfile profile, String alias) {
        return accountService.findByAlias(profile, alias)
                .orElseThrow(() -> new IllegalArgumentException("No encontré esa cuenta. Usa /cuenta lista."));
    }

    private BigDecimal parseAmount(String value) {
        try { BigDecimal amount = new BigDecimal(value); if (amount.signum() <= 0) throw new NumberFormatException(); return amount; }
        catch (NumberFormatException exception) { throw new IllegalArgumentException("El monto debe ser un número mayor a cero."); }
    }
    private LocalDate parseDate(String value) {
        try { return LocalDate.parse(value); }
        catch (DateTimeParseException exception) { throw new IllegalArgumentException("La fecha debe usar formato yyyy-mm-dd."); }
    }
}
