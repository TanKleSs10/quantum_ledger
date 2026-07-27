package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AiDTOs.AiRequest;
import com.quantummd.quantumledger.dto.AiDTOs.AiResult;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryAiSuggestion;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryResolution;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.CategoryKeyword;
import com.quantummd.quantumledger.entity.CategoryType;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.service.AiService;
import com.quantummd.quantumledger.service.CategoryService;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class ResolveCategoryUseCase {
    private static final String CATEGORY_RESOLUTION_PURPOSE = "category-resolution";
    private static final String NO_CATEGORIES_MESSAGE = "No hay categorías disponibles para clasificar el movimiento.";
    private static final String INVALID_AI_RESPONSE_MESSAGE = "No pude interpretar la sugerencia de la IA.";

    private final CategoryService categoryService;
    private final AiService aiService;

    public ResolveCategoryUseCase(CategoryService categoryService, AiService aiService) {
        this.categoryService = categoryService;
        this.aiService = aiService;
    }

    @Transactional
    public CategoryResolution resolve(
            FinancialProfile profile,
            String description,
            BigDecimal amount,
            String accountAlias
    ) {
        System.out.println("[ResolveCategoryUseCase] resolving category: profileId="
                + profile.getId()
                + ", amount=" + amount
                + ", accountAlias='" + accountAlias + "'");

        List<String> keywordCandidates = keywordCandidates(description);
        return categoryService.findMatchingKeyword(profile, CategoryType.EXPENSE, keywordCandidates)
                .map(this::resolvedByKeyword)
                .orElseGet(() -> resolveWithAi(
                        profile,
                        description,
                        amount,
                        accountAlias,
                        primaryKeyword(keywordCandidates)
                ));
    }

    @Transactional
    public CategoryResolution suggest(
            FinancialProfile profile,
            String description,
            BigDecimal amount,
            String accountAlias
    ) {
        List<String> keywordCandidates = keywordCandidates(description);
        return resolveWithAi(
                profile,
                description,
                amount,
                accountAlias,
                primaryKeyword(keywordCandidates)
        );
    }

    private CategoryResolution resolvedByKeyword(CategoryKeyword keyword) {
        System.out.println("[ResolveCategoryUseCase] category resolved by keyword: categoryId="
                + keyword.getCategory().getId()
                + ", keyword='" + keyword.getKeyword() + "'");
        return CategoryResolution.resolved(keyword.getCategory(), keyword.getKeyword());
    }

    private CategoryResolution resolveWithAi(
            FinancialProfile profile,
            String description,
            BigDecimal amount,
            String accountAlias,
            String fallbackKeyword
    ) {
        List<Category> categories =
                categoryService.findAvailableForProfile(profile, CategoryType.EXPENSE);
        if (categories.isEmpty()) {
            return CategoryResolution.pending(fallbackKeyword, NO_CATEGORIES_MESSAGE);
        }

        AiResult<CategoryAiSuggestion> aiResult = aiService.generate(new AiRequest(
                CATEGORY_RESOLUTION_PURPOSE,
                categoryInstruction(categories),
                movementInput(description, amount, accountAlias)
        ), CategoryAiSuggestion.class);
        if (!aiResult.successful()) {
            System.out.println("[ResolveCategoryUseCase] category pending: " + aiResult.message());
            return CategoryResolution.pending(fallbackKeyword, aiResult.message());
        }

        return validateAiSuggestion(aiResult.value(), categories, fallbackKeyword);
    }

    private CategoryResolution validateAiSuggestion(
            CategoryAiSuggestion suggestion,
            List<Category> categories,
            String fallbackKeyword
    ) {
        try {
            Category category = categories.stream()
                    .filter(candidate -> candidate.getId().equals(suggestion.categoryId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unknown category"));
            String keyword = TextNormalizers.matchingKeyword(suggestion.keyword());

            if (keyword == null || suggestion.confidence() < 0 || suggestion.confidence() > 100) {
                throw new IllegalArgumentException("Invalid AI suggestion values");
            }

            BigDecimal confidence = BigDecimal.valueOf(suggestion.confidence()).movePointLeft(2);
            String message = "Te sugiero la categoría " + category.getName() + ".";
            return CategoryResolution.suggested(category, keyword, confidence, message);
        } catch (IllegalArgumentException exception) {
            System.out.println("[ResolveCategoryUseCase] invalid AI response: error='"
                    + exception.getMessage() + "'");
            return CategoryResolution.pending(fallbackKeyword, INVALID_AI_RESPONSE_MESSAGE);
        }
    }

    private String categoryInstruction(List<Category> categories) {
        StringBuilder instruction = new StringBuilder("""
                Clasifica el movimiento usando exclusivamente una de las categorías disponibles.
                categoryId debe ser el identificador de una categoría de la lista.
                keyword debe ser una palabra breve tomada de la descripción.
                confidence debe ser un entero entre 0 y 100.
                Categorías disponibles:
                """);

        for (Category category : categories) {
            instruction.append(category.getId())
                    .append('|')
                    .append(promptValue(category.getName()))
                    .append('|')
                    .append(promptValue(category.getDescription()))
                    .append('\n');
        }
        return instruction.toString();
    }

    private String movementInput(String description, BigDecimal amount, String accountAlias) {
        return "Monto: " + amount
                + "\nMétodo de pago: " + promptValue(accountAlias)
                + "\nDescripción: " + promptValue(description);
    }

    private String promptValue(String value) {
        if (value == null) {
            return "";
        }
        return value.replace('|', ' ').replace('\n', ' ').trim();
    }

    private String primaryKeyword(List<String> candidates) {
        if (candidates.isEmpty()) {
            return null;
        }

        return candidates.size() == 1 ? candidates.get(0) : candidates.get(candidates.size() - 1);
    }

    private List<String> keywordCandidates(String description) {
        String normalizedDescription = TextNormalizers.matchingKeyword(description);
        if (normalizedDescription == null) {
            return List.of();
        }

        Set<String> candidates = new LinkedHashSet<>();
        candidates.add(normalizedDescription);
        for (String word : normalizedDescription.split("\\s+")) {
            if (word.length() > 2) {
                candidates.add(word);
            }
        }

        return new ArrayList<>(candidates);
    }
}
