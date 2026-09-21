package com.quantummd.quantumledger.usecase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryResolution;
import com.quantummd.quantumledger.dto.DraftDTOs.DraftCandidate;
import com.quantummd.quantumledger.dto.DraftDTOs.DraftResult;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateMovementRequest;
import com.quantummd.quantumledger.dto.MovementDTOs.CreatePendingCategorizationRequest;
import com.quantummd.quantumledger.entity.*;
import com.quantummd.quantumledger.service.*;
import com.quantummd.quantumledger.utils.PublicCodeGenerator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
public class MovementDraftUseCase {
    private static final Logger log = LoggerFactory.getLogger(MovementDraftUseCase.class);
    private static final int CODE_ATTEMPTS = 5;
    private final FinancialAccessGuard accessGuard;
    private final MovementDraftService draftService;
    private final AccountService accountService;
    private final MovementService movementService;
    private final PendingCategorizationService pendingService;
    private final ResolveCategoryUseCase categoryUseCase;
    private final NotificationQueueService notificationQueueService;

    public MovementDraftUseCase(FinancialAccessGuard accessGuard, MovementDraftService draftService,
                                AccountService accountService, MovementService movementService,
                                PendingCategorizationService pendingService, ResolveCategoryUseCase categoryUseCase,
                                NotificationQueueService notificationQueueService) {
        this.accessGuard = accessGuard; this.draftService = draftService; this.accountService = accountService;
        this.movementService = movementService; this.pendingService = pendingService; this.categoryUseCase = categoryUseCase;
        this.notificationQueueService = notificationQueueService;
    }

    @Transactional
    public DraftResult create(Channel channel, String externalId, DraftCandidate candidate) {
        AuthorizedFinancialContext context = accessGuard.requireAuthorizedProfile(channel, externalId);
        MovementDraft draft = new MovementDraft();
        draft.setFinancialProfile(context.profile()); draft.setOriginIdentity(context.identity());
        draft.setShortCode(generateCode(context.profile())); draft.setOperation(MovementDraftOperation.CREATE);
        draft.setStatus(MovementDraftStatus.OPEN); draft.setMovementType(MovementType.EXPENSE);
        draft.setAmount(candidate.amount()); draft.setMovementDate(candidate.date() == null ? LocalDate.now() : candidate.date());
        draft.setDescription(candidate.description()); draft.setRawInput(candidate.rawInput());
        draft.setExpiresAt(LocalDateTime.now().plusDays(7));
        if (candidate.accountAlias() != null) {
            accountService.findByAlias(context.profile(), candidate.accountAlias()).ifPresent(draft::setSourceAccount);
        }
        draftService.save(draft);
        notificationQueueService.scheduleDraftReminder(draft, context.identity());
        log.info("event=movement_draft outcome=created code={} missingFieldCount={}",
                draft.getShortCode(), missingFields(draft).size());
        return new DraftResult(draft, missingFields(draft), false);
    }

    public List<MovementDraft> listOpen(Channel channel, String externalId) {
        AuthorizedFinancialContext context = accessGuard.requireAuthorizedProfile(channel, externalId);
        return draftService.listOpen(context.profile());
    }

    public List<PendingCategorization> listOpenCategorizations(Channel channel, String externalId) {
        AuthorizedFinancialContext context = accessGuard.requireAuthorizedProfile(channel, externalId);
        return pendingService.listOpen(context.profile());
    }

    @Transactional
    public DraftResult update(Channel channel, String externalId, String code, String field, String value) {
        AuthorizedFinancialContext context = accessGuard.requireAuthorizedProfile(channel, externalId);
        MovementDraft draft = requireOpen(context.profile(), code);
        applyField(draft, context.profile(), field, value);
        List<String> missing = missingFields(draft);
        if (!missing.isEmpty()) {
            draftService.save(draft);
            log.info("event=movement_draft outcome=updated code={} missingFieldCount={}",
                    draft.getShortCode(), missing.size());
            return new DraftResult(draft, missing, false);
        }
        Movement movement = createMovement(context, draft);
        draftService.complete(draft, movement);
        notificationQueueService.cancelPending(draft);
        log.info("event=movement_draft outcome=completed code={} movementCode={}",
                draft.getShortCode(), movement.getPublicCode());
        return new DraftResult(draft, List.of(), true);
    }

    @Transactional
    public void cancel(Channel channel, String externalId, String code) {
        AuthorizedFinancialContext context = accessGuard.requireAuthorizedProfile(channel, externalId);
        MovementDraft draft = requireOpen(context.profile(), code);
        draftService.cancel(draft);
        notificationQueueService.cancelPending(draft);
        log.info("event=movement_draft outcome=cancelled code={}", draft.getShortCode());
    }

    private MovementDraft requireOpen(FinancialProfile profile, String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9]{5}")) throw new IllegalArgumentException("El código debe contener 5 caracteres.");
        MovementDraft draft = draftService.findForUpdate(profile, normalized);
        if (draft.getStatus() != MovementDraftStatus.OPEN) throw new IllegalArgumentException("La captura ya no está abierta.");
        if (draft.getExpiresAt().isBefore(LocalDateTime.now())) {
            draftService.expire(draft); throw new IllegalArgumentException("La captura expiró. Registra nuevamente los datos.");
        }
        return draft;
    }

    private void applyField(MovementDraft draft, FinancialProfile profile, String field, String value) {
        String key = field == null ? "" : field.trim().toLowerCase(Locale.ROOT);
        String clean = value == null ? "" : value.trim();
        switch (key) {
            case "cuenta" -> draft.setSourceAccount(accountService.findByAlias(profile, clean)
                    .orElseThrow(() -> new IllegalArgumentException("No encontré esa cuenta. Usa /cuenta lista.")));
            case "monto" -> draft.setAmount(parsePositiveAmount(clean));
            case "descripcion", "descripción" -> { if (clean.isBlank()) throw new IllegalArgumentException("La descripción es obligatoria."); draft.setDescription(clean); }
            case "fecha" -> draft.setMovementDate(parseDate(clean));
            default -> throw new IllegalArgumentException("Campo inválido. Usa cuenta, monto, descripción o fecha.");
        }
    }

    private BigDecimal parsePositiveAmount(String value) {
        try {
            BigDecimal amount = new BigDecimal(value);
            if (amount.signum() <= 0) throw new IllegalArgumentException("El monto debe ser mayor a cero.");
            return amount;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("El monto debe ser un número mayor a cero.");
        }
    }

    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (java.time.format.DateTimeParseException exception) {
            throw new IllegalArgumentException("La fecha debe usar formato yyyy-mm-dd.");
        }
    }

    private Movement createMovement(AuthorizedFinancialContext context, MovementDraft draft) {
        Optional<CategoryResolution> category = categoryUseCase.resolveByKeyword(context.profile(), draft.getDescription());
        CategorizationStatus status = category.isPresent() ? CategorizationStatus.CONFIRMED : CategorizationStatus.PENDING;
        Movement movement = movementService.create(new CreateMovementRequest(context.profile(), context.identity(),
                generateMovementCode(context.profile()), draft.getSourceAccount(), null,
                category.map(CategoryResolution::category).orElse(null), status, MovementType.EXPENSE,
                draft.getAmount(), draft.getDescription(), draft.getRawInput(), draft.getMovementDate(),
                MovementPurpose.PERSONAL, false, context.identity().getChannel()));
        if (category.isEmpty()) pendingService.create(new CreatePendingCategorizationRequest(
                context.identity(), movement, null, movement.getDescription(), null, BigDecimal.ZERO));
        return movement;
    }

    private List<String> missingFields(MovementDraft draft) {
        List<String> missing = new ArrayList<>();
        if (draft.getAmount() == null) missing.add("monto");
        if (draft.getSourceAccount() == null) missing.add("cuenta");
        if (draft.getDescription() == null || draft.getDescription().isBlank()) missing.add("descripcion");
        return missing;
    }

    private String generateCode(FinancialProfile profile) {
        for (int i = 0; i < CODE_ATTEMPTS; i++) { String code = PublicCodeGenerator.generate(); if (!draftService.existsCode(profile, code)) return code; }
        throw new IllegalStateException("No fue posible generar el código de captura.");
    }
    private String generateMovementCode(FinancialProfile profile) {
        for (int i = 0; i < CODE_ATTEMPTS; i++) { String code = PublicCodeGenerator.generate(); if (!movementService.existsByPublicCode(profile, code)) return code; }
        throw new IllegalStateException("No fue posible generar el código de movimiento.");
    }
}
