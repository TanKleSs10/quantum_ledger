package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.CategoryKeyword;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.CategoryType;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryKeywordRepository extends JpaRepository<CategoryKeyword, Long> {
    List<CategoryKeyword> findAllByFinancialProfileIsNull();

    @Deprecated
    @Query("""
            select ck
            from CategoryKeyword ck
            join fetch ck.category c
            where ck.keyword in :keywords
            and (c.user is null or c.user = :user)
            order by LENGTH(ck.keyword) desc
            """)
    List<CategoryKeyword> findMatchingKeywords(
            @Param("user") User user,
            @Param("keywords") List<String> keywords,
            Pageable pageable
    );

    @Deprecated
    boolean existsByCategoryAndKeyword(Category category, String keyword);

    @Query("""
            select ck
            from CategoryKeyword ck
            join fetch ck.category c
            where ck.active = true
            and c.active = true
            and c.categoryType = :categoryType
            and ck.keyword in :keywords
            and (
                (
                    ck.financialProfile = :financialProfile
                    and (c.financialProfile = :financialProfile or c.financialProfile is null)
                )
                or (
                    ck.financialProfile is null
                    and c.financialProfile is null
                )
            )
            order by
                case when ck.financialProfile = :financialProfile then 0 else 1 end,
                length(ck.keyword) desc
            """)
    List<CategoryKeyword> findMatchingKeywordsForProfile(
            @Param("financialProfile") FinancialProfile financialProfile,
            @Param("categoryType") CategoryType categoryType,
            @Param("keywords") List<String> keywords,
            Pageable pageable
    );

    boolean existsByFinancialProfileAndCategoryAndKeywordAndActiveTrue(
            FinancialProfile financialProfile,
            Category category,
            String keyword
    );
}
