package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.CategoryKeyword;
import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryKeywordRepository extends JpaRepository<CategoryKeyword, Long> {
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

    boolean existsByCategoryAndKeyword(Category category, String keyword);
}
