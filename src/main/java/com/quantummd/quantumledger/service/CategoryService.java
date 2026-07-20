package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.CategoryKeyword;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.repository.CategoryKeywordRepository;
import com.quantummd.quantumledger.repository.CategoryRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {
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
    public List<Category> findAvailableForUser(User user) {
        return categoryRepository.findAvailableForUser(user);
    }

    @Transactional(readOnly = true)
    public Optional<CategoryKeyword> findMatchingKeyword(User user, List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return Optional.empty();
        }

        return categoryKeywordRepository.findMatchingKeywords(user, keywords, PageRequest.of(0, 1))
                .stream()
                .findFirst();
    }

    @Transactional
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
        System.out.println("[CategoryService] category keyword saved: categoryId="
                + category.getId()
                + ", keyword='" + normalizedKeyword + "'");
    }
}
