package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategorizationResult;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryList;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryResolution;
import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.CategoryType;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementStatus;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.entity.PendingCategorization;
import com.quantummd.quantumledger.service.CategoryService;
import com.quantummd.quantumledger.service.MovementService;
import com.quantummd.quantumledger.service.PendingCategorizationService;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Component
public class CategorizationUseCase {
    private final FinancialAccessGuard financialAccessGuard;
    private final PendingCategorizationService pendingService;
    private final CategoryService categoryService;
    private final MovementService movementService;
    private final ResolveCategoryUseCase resolveCategoryUseCase;

    public CategorizationUseCase(
            FinancialAccessGuard financialAccessGuard,
            PendingCategorizationService pendingService,
            CategoryService categoryService,
            MovementService movementService,
            ResolveCategoryUseCase resolveCategoryUseCase
    ) {
        this.financialAccessGuard = financialAccessGuard;
        this.pendingService = pendingService;
        this.categoryService = categoryService;
        this.movementService = movementService;
        this.resolveCategoryUseCase = resolveCategoryUseCase;
    }

    @Transactional(readOnly = true)
    public CategoryList listCategories(
            Channel channel,
            String externalId,
            String parentName
    ) {
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        List<Category> categories =
                categoryService.findAvailableForProfile(context.profile(), CategoryType.EXPENSE);

        if (parentName == null || parentName.isBlank()) {
            return new CategoryList(null, categoryNames(categories, null));
        }

        String normalizedParentName = TextNormalizers.matchingKeyword(parentName);
        Category parent = categories.stream()
                .filter(category -> category.getParent() == null)
                .filter(category -> category.getNormalizedName().equals(normalizedParentName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No encontré ese grupo de categorías. Usa /categoria listar para consultar los disponibles."
                ));

        return new CategoryList(parent.getName(), categoryNames(categories, parent.getId()));
    }

    @Transactional
    public CategorizationResult accept(
            Channel channel,
            String externalId,
            String movementCode
    ) {
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        PendingCategorization pending = pendingService.findOpen(context.profile(), movementCode);
        validatePendingMovement(pending);

        Category suggestedCategory = pending.getSuggestedCategory();
        if (suggestedCategory == null) {
            throw new IllegalArgumentException(
                    "Este movimiento todavía no tiene una categoría sugerida."
            );
        }

        Category availableCategory = categoryService.findAvailableById(
                        context.profile(),
                        CategoryType.EXPENSE,
                        suggestedCategory.getId()
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "La categoría sugerida ya no está disponible."
                ));

        return confirm(context, pending, availableCategory);
    }

    @Transactional
    public CategorizationResult choose(
            Channel channel,
            String externalId,
            String movementCode,
            String categoryName
    ) {
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        PendingCategorization pending = pendingService.findOpen(context.profile(), movementCode);
        validatePendingMovement(pending);

        Category category = findCategory(context, categoryName);

        return confirm(context, pending, category);
    }

    public CategorizationResult suggest(
            Channel channel,
            String externalId,
            String movementCode,
            String description
    ) {
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        PendingCategorization pending = pendingService.findOpen(context.profile(), movementCode);
        validatePendingMovement(pending);

        String detailedDescription = TextNormalizers.trimmedOriginal(description);
        if (detailedDescription == null) {
            throw new IllegalArgumentException(
                    "Agrega una descripción más detallada para solicitar otra sugerencia."
            );
        }

        Movement movement = pending.getMovement();
        Account sourceAccount = movement.getSourceAccount();
        if (sourceAccount == null) {
            throw new IllegalArgumentException(
                    "El movimiento no tiene una cuenta de origen disponible."
            );
        }

        CategoryResolution resolution = resolveCategoryUseCase.suggest(
                context.profile(),
                detailedDescription,
                movement.getAmount(),
                sourceAccount.getAlias()
        );

        pendingService.updateSuggestion(
                pending,
                resolution.category(),
                detailedDescription,
                resolution.keyword(),
                resolution.confidence()
        );

        return new CategorizationResult(
                movement.getPublicCode(),
                resolution.category() == null ? null : resolution.category().getName(),
                false,
                resolution.message()
        );
    }

    private CategorizationResult confirm(
            AuthorizedFinancialContext context,
            PendingCategorization pending,
            Category category
    ) {
        Movement movement = pending.getMovement();
        movementService.confirmCategory(movement, category);
        categoryService.saveConfirmedKeyword(
                context.profile(),
                category,
                pending.getSuggestedKeyword()
        );
        pendingService.markResolved(
                pending,
                context.identity().getUser(),
                context.identity()
        );

        return new CategorizationResult(
                movement.getPublicCode(),
                category.getName(),
                true,
                "Categoría confirmada."
        );
    }

    private void validatePendingMovement(PendingCategorization pending) {
        Movement movement = pending.getMovement();
        if (movement.getStatus() != MovementStatus.ACTIVE) {
            throw new IllegalArgumentException("El movimiento está anulado.");
        }

        if (movement.getMovementType() != MovementType.EXPENSE) {
            throw new IllegalArgumentException(
                    "Solo los gastos pueden resolverse con este flujo de categorización."
            );
        }

        if (movement.getCategorizationStatus() != CategorizationStatus.PENDING) {
            throw new IllegalArgumentException("El movimiento ya está categorizado.");
        }
    }

    private List<String> categoryNames(List<Category> categories, Long parentId) {
        return categories.stream()
                .filter(category -> parentId == null
                        ? category.getParent() == null
                        : category.getParent() != null && category.getParent().getId().equals(parentId))
                .map(Category::getName)
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private Category findCategory(
            AuthorizedFinancialContext context,
            String categoryReference
    ) {
        String[] path = categoryReference.split("\\s*>\\s*", 2);
        String parentName = path.length == 2 ? TextNormalizers.matchingKeyword(path[0]) : null;
        String categoryName = TextNormalizers.matchingKeyword(path[path.length - 1]);

        List<Category> available = categoryService.findAvailableByName(
                        context.profile(),
                        CategoryType.EXPENSE,
                        categoryName
                );
        List<Category> matches = available
                .stream()
                .filter(category -> parentName == null
                        || category.getParent() != null
                        && category.getParent().getNormalizedName().equals(parentName))
                .toList();

        if (matches.isEmpty()) {
            if (available.size() == 1 && available.getFirst().getParent() != null) {
                Category category = available.getFirst();
                throw new IllegalArgumentException(
                        "Esa categoría pertenece a " + category.getParent().getName()
                                + ". Usa: " + category.getParent().getName() + " > " + category.getName()
                );
            }
            throw new IllegalArgumentException(
                    "No encontré esa categoría de gasto. Usa /categoria listar para consultar las disponibles."
            );
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException(
                    "Ese nombre existe en más de un grupo. Usa: Grupo > Opción. "
                            + "Consulta /categoria listar para elegir el grupo correcto."
            );
        }

        return matches.getFirst();
    }
}
