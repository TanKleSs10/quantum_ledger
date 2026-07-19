package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementPurpose;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.entity.PendingCategorization;
import com.quantummd.quantumledger.entity.PendingCategorizationStatus;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.AccountRepository;
import com.quantummd.quantumledger.repository.MovementRepository;
import com.quantummd.quantumledger.repository.PendingCategorizationRepository;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class MovementService {
    private final MovementRepository movementRepository;
    private final AccountRepository accountRepository;
    private final UserChannelIdentityRepository channelIdentityRepository;
    private final PendingCategorizationRepository pendingCategorizationRepository;
    private final CategoryResolverService categoryResolverService;

    public MovementService(
            MovementRepository movementRepository,
            AccountRepository accountRepository,
            UserChannelIdentityRepository channelIdentityRepository,
            PendingCategorizationRepository pendingCategorizationRepository,
            CategoryResolverService categoryResolverService
    ) {
        this.movementRepository = movementRepository;
        this.accountRepository = accountRepository;
        this.channelIdentityRepository = channelIdentityRepository;
        this.pendingCategorizationRepository = pendingCategorizationRepository;
        this.categoryResolverService = categoryResolverService;
    }

    @Transactional
    public MovementResult createExpense(CreateExpenseRequest request) {
        System.out.println("[MovementService] create expense started: channel="
                + request.channel()
                + ", externalId=" + request.externalId()
                + ", amount=" + request.amount()
                + ", accountAlias='" + request.accountAlias() + "'");
        UserChannelIdentity identity = findIdentity(request.channel(), request.externalId());
        FinancialProfile profile = activeProfile(identity);
        Account account = accountRepository
                .findByFinancialProfileAndAlias(profile, TextNormalizers.matchingKeyword(request.accountAlias()))
                .orElseThrow(() -> new IllegalArgumentException("No encontré esa cuenta. Usa /cuenta lista para revisar tus cuentas."));

        CategoryResolverService.CategoryResolution resolution = categoryResolverService.resolve(
                profile,
                request.description(),
                request.amount(),
                account.getAlias()
        );

        Movement movement = new Movement();
        movement.setFinancialProfile(profile);
        movement.setAccount(account);
        movement.setCategory(resolution.category());
        movement.setCategorizationStatus(resolution.confirmed() ? CategorizationStatus.CONFIRMED : CategorizationStatus.PENDING);
        movement.setMovementType(MovementType.EXPENSE);
        movement.setAmount(requirePositiveAmount(request.amount()));
        movement.setDescription(requireDescription(request.description()));
        movement.setRawInput(requireRawInput(request.rawInput()));
        movement.setMovementDate(request.movementDate() == null ? LocalDate.now() : request.movementDate());
        movement.setMovementPurpose(MovementPurpose.PERSONAL);
        movement.setFixed(false);
        movement.setChannel(request.channel());

        Movement savedMovement = movementRepository.save(movement);
        if (!resolution.confirmed()) {
            createPendingCategorization(identity, savedMovement, resolution);
        }

        System.out.println("[MovementService] expense saved: movementId="
                + savedMovement.getId()
                + ", categorizationStatus=" + savedMovement.getCategorizationStatus());
        return new MovementResult(savedMovement, resolution.suggestedCategory(), resolution.keyword(), resolution.confidence());
    }

    @Transactional
    public MovementResult acceptPendingCategory(Channel channel, String externalId) {
        PendingCategorization pending = findOpenPending(channel, externalId);
        Category category = pending.getSuggestedCategory();
        if (category == null) {
            throw new IllegalArgumentException("No tengo una categoría sugerida para aceptar. Usa /categoria elegir [categoría].");
        }

        return resolvePending(pending, category, pending.getSuggestedKeyword());
    }

    @Transactional
    public MovementResult choosePendingCategory(Channel channel, String externalId, String categoryName) {
        PendingCategorization pending = findOpenPending(channel, externalId);
        FinancialProfile profile = activeProfile(pending.getIdentity());
        Category category = categoryResolverService.findCategoryByName(profile, categoryName);
        String keyword = pending.getSuggestedKeyword() == null
                ? categoryResolverService.primaryKeyword(pending.getOriginalDescription())
                : pending.getSuggestedKeyword();

        return resolvePending(pending, category, keyword);
    }

    @Transactional
    public MovementResult suggestPendingCategory(Channel channel, String externalId, String description) {
        PendingCategorization pending = findOpenPending(channel, externalId);
        Movement movement = pending.getMovement();
        FinancialProfile profile = activeProfile(pending.getIdentity());
        String improvedDescription = requireDescription(description);

        CategoryResolverService.CategorySuggestion suggestion = categoryResolverService.suggestAgain(
                        profile,
                        improvedDescription,
                        movement.getAmount(),
                        movement.getAccount().getAlias()
                )
                .orElseThrow(() -> new IllegalArgumentException("No pude generar otra sugerencia. Usa /categoria elegir [categoría]."));

        pending.setOriginalDescription(improvedDescription);
        pending.setSuggestedCategory(suggestion.category());
        pending.setSuggestedKeyword(suggestion.keyword());
        pending.setConfidence(suggestion.confidence());
        movement.setDescription(improvedDescription);

        System.out.println("[MovementService] pending categorization suggestion updated: movementId="
                + movement.getId()
                + ", categoryId=" + suggestion.category().getId());
        return new MovementResult(movement, suggestion.category(), suggestion.keyword(), suggestion.confidence());
    }

    private void createPendingCategorization(
            UserChannelIdentity identity,
            Movement movement,
            CategoryResolverService.CategoryResolution resolution
    ) {
        PendingCategorization pending = new PendingCategorization();
        pending.setIdentity(identity);
        pending.setMovement(movement);
        pending.setSuggestedCategory(resolution.suggestedCategory());
        pending.setOriginalDescription(movement.getDescription());
        pending.setSuggestedKeyword(resolution.keyword());
        pending.setConfidence(resolution.confidence());
        pendingCategorizationRepository.save(pending);
        System.out.println("[MovementService] pending categorization saved: movementId=" + movement.getId());
    }

    private MovementResult resolvePending(PendingCategorization pending, Category category, String keyword) {
        Movement movement = pending.getMovement();
        movement.setCategory(category);
        movement.setCategorizationStatus(CategorizationStatus.CONFIRMED);
        pending.setStatus(PendingCategorizationStatus.RESOLVED);
        pending.setResolvedAt(LocalDateTime.now());
        categoryResolverService.saveKeyword(category, keyword);

        System.out.println("[MovementService] pending categorization resolved: movementId="
                + movement.getId()
                + ", categoryId=" + category.getId());
        return new MovementResult(movement, category, keyword, pending.getConfidence());
    }

    private PendingCategorization findOpenPending(Channel channel, String externalId) {
        UserChannelIdentity identity = findIdentity(channel, externalId);
        return pendingCategorizationRepository
                .findFirstByIdentityAndStatusOrderByCreatedAtDesc(identity, PendingCategorizationStatus.OPEN)
                .orElseThrow(() -> new IllegalArgumentException("No tienes gastos pendientes de categorizar."));
    }

    private UserChannelIdentity findIdentity(Channel channel, String externalId) {
        return channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .orElseThrow(() -> new IllegalArgumentException("Primero debes iniciar con /start."));
    }

    private FinancialProfile activeProfile(UserChannelIdentity identity) {
        FinancialProfile profile = identity.getActiveProfile();
        if (profile == null) {
            throw new IllegalArgumentException("Primero debes iniciar con /start.");
        }

        return profile;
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

    public record CreateExpenseRequest(
            Channel channel,
            String externalId,
            LocalDate movementDate,
            BigDecimal amount,
            String accountAlias,
            String description,
            String rawInput
    ) {
    }

    public record MovementResult(
            Movement movement,
            Category suggestedCategory,
            String keyword,
            BigDecimal confidence
    ) {
    }
}
