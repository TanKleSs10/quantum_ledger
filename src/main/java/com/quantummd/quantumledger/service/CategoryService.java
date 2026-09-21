package com.quantummd.quantumledger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.CategoryKeyword;
import com.quantummd.quantumledger.entity.CategoryKeywordSource;
import com.quantummd.quantumledger.entity.CategoryType;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.repository.CategoryKeywordRepository;
import com.quantummd.quantumledger.repository.CategoryRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {
    private static final Logger log = LoggerFactory.getLogger(CategoryService.class);
    private final CategoryKeywordRepository categoryKeywordRepository;
    private final CategoryRepository categoryRepository;

    public CategoryService(
            CategoryKeywordRepository categoryKeywordRepository,
            CategoryRepository categoryRepository
    ) {
        this.categoryKeywordRepository = categoryKeywordRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<Category> findAvailableForProfile(FinancialProfile profile, CategoryType categoryType) {
        return categoryRepository.findAvailableForProfile(profile, categoryType);
    }

    @Transactional(readOnly = true)
    public Optional<CategoryKeyword> findMatchingKeyword(
            FinancialProfile profile,
            CategoryType categoryType,
            List<String> keywords
    ) {
        if (keywords == null || keywords.isEmpty()) {
            return Optional.empty();
        }

        return categoryKeywordRepository.findMatchingKeywordsForProfile(
                        profile,
                        categoryType,
                        keywords,
                        PageRequest.of(0, 1)
                )
                .stream()
                .findFirst();
    }

    @Transactional(readOnly = true)
    public List<Category> findAvailableByName(
            FinancialProfile profile,
            CategoryType categoryType,
            String categoryName
    ) {
        String normalizedName = TextNormalizers.matchingKeyword(categoryName);
        if (normalizedName == null) {
            return List.of();
        }

        return categoryRepository.findAvailableByNormalizedName(
                profile,
                categoryType,
                normalizedName,
                PageRequest.of(0, 100)
        );
    }

    @Transactional(readOnly = true)
    public Optional<Category> findAvailableById(
            FinancialProfile profile,
            CategoryType categoryType,
            Long categoryId
    ) {
        if (categoryId == null) {
            return Optional.empty();
        }

        return categoryRepository.findAvailableById(profile, categoryType, categoryId);
    }

    @Transactional
    public void saveConfirmedKeyword(
            FinancialProfile profile,
            Category category,
            String keyword
    ) {
        String normalizedKeyword = TextNormalizers.matchingKeyword(keyword);
        if (profile == null || category == null || normalizedKeyword == null) {
            return;
        }

        if (categoryKeywordRepository.existsByFinancialProfileAndCategoryAndKeywordAndActiveTrue(
                profile,
                category,
                normalizedKeyword
        )) {
            return;
        }

        CategoryKeyword categoryKeyword = new CategoryKeyword();
        categoryKeyword.setFinancialProfile(profile);
        categoryKeyword.setCategory(category);
        categoryKeyword.setKeyword(normalizedKeyword);
        categoryKeyword.setSource(CategoryKeywordSource.USER_CONFIRMED);
        categoryKeyword.setConfirmedAt(LocalDateTime.now());
        categoryKeywordRepository.save(categoryKeyword);
        log.info("event=category_keyword outcome=created categoryId={} source={}",
                category.getId(), CategoryKeywordSource.USER_CONFIRMED);
    }
}
