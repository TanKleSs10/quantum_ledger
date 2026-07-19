package com.quantummd.quantumledger.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class AiCategoryService {
    public Optional<AiCategorySuggestion> suggestCategory(
            String description,
            BigDecimal amount,
            String accountAlias,
            List<CategoryOption> categories
    ) {
        System.out.println("[AiCategoryService] AI categorization not configured. Returning empty suggestion.");
        return Optional.empty();
    }

    public record CategoryOption(
            Long id,
            String name,
            String description
    ) {
    }

    public record AiCategorySuggestion(
            String categoryName,
            String keyword,
            BigDecimal confidence
    ) {
    }
}
