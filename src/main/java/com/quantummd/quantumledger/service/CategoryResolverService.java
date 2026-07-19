package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.CategoryKeyword;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.repository.CategoryKeywordRepository;
import com.quantummd.quantumledger.repository.CategoryRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class CategoryResolverService {
    private static final BigDecimal AUTO_CONFIRM_CONFIDENCE = new BigDecimal("0.80");
    private static final BigDecimal MIN_SUGGESTION_CONFIDENCE = new BigDecimal("0.50");

    private final CategoryRepository categoryRepository;
    private final CategoryKeywordRepository categoryKeywordRepository;
    private final AiCategoryService aiCategoryService;

    public CategoryResolverService(
            CategoryRepository categoryRepository,
            CategoryKeywordRepository categoryKeywordRepository,
            AiCategoryService aiCategoryService
    ) {
        this.categoryRepository = categoryRepository;
        this.categoryKeywordRepository = categoryKeywordRepository;
        this.aiCategoryService = aiCategoryService;
    }

    public CategoryResolution resolve(
            FinancialProfile profile,
            String description,
            BigDecimal amount,
            String accountAlias
    ) {
        List<String> keywordCandidates = keywordCandidates(description);
        if (!keywordCandidates.isEmpty()) {
            Optional<CategoryKeyword> keyword = categoryKeywordRepository
                    .findMatchingKeywords(profile.getUser(), keywordCandidates, PageRequest.of(0, 1))
                    .stream()
                    .findFirst();

            if (keyword.isPresent()) {
                Category category = keyword.get().getCategory();
                System.out.println("[CategoryResolverService] category resolved by keyword: categoryId="
                        + category.getId()
                        + ", keyword='" + keyword.get().getKeyword() + "'");
                return CategoryResolution.confirmed(category, keyword.get().getKeyword());
            }
        }

        List<AiCategoryService.CategoryOption> categories = categoryRepository.findAvailableForUser(profile.getUser())
                .stream()
                .map(category -> new AiCategoryService.CategoryOption(
                        category.getId(),
                        category.getName(),
                        category.getDescription()
                ))
                .toList();

        Optional<AiCategoryService.AiCategorySuggestion> suggestion = aiCategoryService.suggestCategory(
                description,
                amount,
                accountAlias,
                categories
        );

        if (suggestion.isEmpty()) {
            System.out.println("[CategoryResolverService] category pending: no keyword and no AI suggestion");
            return CategoryResolution.pending(null, primaryKeyword(description), BigDecimal.ZERO);
        }

        AiCategoryService.AiCategorySuggestion aiSuggestion = suggestion.get();
        Optional<Category> suggestedCategory = findAvailableByName(profile, aiSuggestion.categoryName());
        if (suggestedCategory.isEmpty()) {
            System.out.println("[CategoryResolverService] category pending: AI suggested unknown category='"
                    + aiSuggestion.categoryName()
                    + "'");
            return CategoryResolution.pending(null, primaryKeyword(description), confidenceOrZero(aiSuggestion.confidence()));
        }

        BigDecimal confidence = confidenceOrZero(aiSuggestion.confidence());
        String keyword = TextNormalizers.matchingKeyword(aiSuggestion.keyword());
        String resolvedKeyword = keyword == null ? primaryKeyword(description) : keyword;
        if (confidence.compareTo(AUTO_CONFIRM_CONFIDENCE) >= 0) {
            saveKeyword(suggestedCategory.get(), resolvedKeyword);
            System.out.println("[CategoryResolverService] category auto-confirmed by AI: categoryId="
                    + suggestedCategory.get().getId()
                    + ", confidence=" + confidence);
            return CategoryResolution.confirmed(suggestedCategory.get(), resolvedKeyword);
        }

        Category category = confidence.compareTo(MIN_SUGGESTION_CONFIDENCE) >= 0 ? suggestedCategory.get() : null;
        System.out.println("[CategoryResolverService] category pending after AI suggestion: confidence=" + confidence);
        return CategoryResolution.pending(category, resolvedKeyword, confidence);
    }

    public Optional<CategorySuggestion> suggestAgain(
            FinancialProfile profile,
            String description,
            BigDecimal amount,
            String accountAlias
    ) {
        List<AiCategoryService.CategoryOption> categories = categoryRepository.findAvailableForUser(profile.getUser())
                .stream()
                .map(category -> new AiCategoryService.CategoryOption(
                        category.getId(),
                        category.getName(),
                        category.getDescription()
                ))
                .toList();

        return aiCategoryService.suggestCategory(description, amount, accountAlias, categories)
                .flatMap(suggestion -> findAvailableByName(profile, suggestion.categoryName())
                        .map(category -> new CategorySuggestion(
                                category,
                                TextNormalizers.matchingKeyword(suggestion.keyword()),
                                confidenceOrZero(suggestion.confidence())
                        )));
    }

    public Category findCategoryByName(FinancialProfile profile, String categoryName) {
        String cleanedName = TextNormalizers.trimmedOriginal(categoryName);
        if (cleanedName == null) {
            throw new IllegalArgumentException("Dime la categoría que quieres usar. Ejemplo: /categoria elegir entretenimiento");
        }

        return findAvailableByName(profile, cleanedName)
                .orElseThrow(() -> new IllegalArgumentException("No encontré esa categoría. Revisa el nombre e intenta de nuevo."));
    }

    private Optional<Category> findAvailableByName(FinancialProfile profile, String categoryName) {
        return categoryRepository.findAvailableByName(profile.getUser(), categoryName, PageRequest.of(0, 1))
                .stream()
                .findFirst();
    }

    public void saveKeyword(Category category, String keyword) {
        String normalizedKeyword = TextNormalizers.matchingKeyword(keyword);
        if (category == null || normalizedKeyword == null) {
            return;
        }

        if (categoryKeywordRepository.existsByCategoryAndKeyword(category, normalizedKeyword)) {
            return;
        }

        CategoryKeyword categoryKeyword = new CategoryKeyword();
        categoryKeyword.setCategory(category);
        categoryKeyword.setKeyword(normalizedKeyword);
        categoryKeywordRepository.save(categoryKeyword);
        System.out.println("[CategoryResolverService] category keyword saved: categoryId="
                + category.getId()
                + ", keyword='" + normalizedKeyword + "'");
    }

    public String primaryKeyword(String description) {
        List<String> candidates = keywordCandidates(description);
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

    private BigDecimal confidenceOrZero(BigDecimal confidence) {
        return confidence == null ? BigDecimal.ZERO : confidence;
    }

    public record CategoryResolution(
            boolean confirmed,
            Category category,
            Category suggestedCategory,
            String keyword,
            BigDecimal confidence
    ) {
        static CategoryResolution confirmed(Category category, String keyword) {
            return new CategoryResolution(true, category, category, keyword, BigDecimal.ONE);
        }

        static CategoryResolution pending(Category suggestedCategory, String keyword, BigDecimal confidence) {
            return new CategoryResolution(false, null, suggestedCategory, keyword, confidence);
        }
    }

    public record CategorySuggestion(
            Category category,
            String keyword,
            BigDecimal confidence
    ) {
    }
}
