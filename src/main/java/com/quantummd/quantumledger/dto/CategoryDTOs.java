package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.Category;

import java.math.BigDecimal;
import java.util.List;

public final class CategoryDTOs {
    private CategoryDTOs() {
    }

    public record CategoryAiSuggestion(
            long categoryId,
            String keyword,
            int confidence
    ) {
    }

    public record CategorizationResult(
            String movementCode,
            String categoryName,
            boolean resolved,
            String detail
    ) {}

    public record CategoryList(
            String parentName,
            List<String> categoryNames
    ) {}

    public record CategoryResolution(
            boolean resolved,
            Category category,
            String keyword,
            BigDecimal confidence,
            String message
    ) {
        public static CategoryResolution resolved(Category category, String keyword) {
            return new CategoryResolution(true, category, keyword, BigDecimal.ONE, null);
        }

        public static CategoryResolution resolved(
                Category category,
                String keyword,
                BigDecimal confidence
        ) {
            return new CategoryResolution(true, category, keyword, confidence, null);
        }

        public static CategoryResolution suggested(
                Category category,
                String keyword,
                BigDecimal confidence,
                String message
        ) {
            return new CategoryResolution(false, category, keyword, confidence, message);
        }

        public static CategoryResolution pending(String keyword, String message) {
            return new CategoryResolution(false, null, keyword, BigDecimal.ZERO, message);
        }
    }
}
