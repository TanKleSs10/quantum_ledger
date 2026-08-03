package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.CategoryType;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllBySystemKeyIsNotNull();

    @Deprecated
    boolean existsByUserIsNullAndNameIgnoreCase(String name);

    @Deprecated
    @Query("""
            select c
            from Category c
            where c.user is null or c.user = :user
            order by c.defaultCategory desc, c.name asc
            """)
    List<Category> findAvailableForUser(@Param("user") User user);

    @Deprecated
    @Query("""
            select c
            from Category c
            where (c.user is null or c.user = :user)
            and lower(c.name) = lower(:name)
            order by case when c.user = :user then 0 else 1 end
            """)
    List<Category> findAvailableByName(
            @Param("user") User user,
            @Param("name") String name,
            Pageable pageable
    );

    @Query("""
            select c
            from Category c
            where c.active = true
            and c.categoryType = :categoryType
            and (c.financialProfile = :financialProfile or c.financialProfile is null)
            order by
                case when c.financialProfile = :financialProfile then 0 else 1 end,
                c.name asc
            """)
    List<Category> findAvailableForProfile(
            @Param("financialProfile") FinancialProfile financialProfile,
            @Param("categoryType") CategoryType categoryType
    );

    @Query("""
            select c
            from Category c
            where c.active = true
            and c.categoryType = :categoryType
            and c.normalizedName = :normalizedName
            and (c.financialProfile = :financialProfile or c.financialProfile is null)
            order by case when c.financialProfile = :financialProfile then 0 else 1 end
            """)
    List<Category> findAvailableByNormalizedName(
            @Param("financialProfile") FinancialProfile financialProfile,
            @Param("categoryType") CategoryType categoryType,
            @Param("normalizedName") String normalizedName,
            Pageable pageable
    );

    @Query("""
            select c
            from Category c
            where c.id = :categoryId
            and c.active = true
            and c.categoryType = :categoryType
            and (c.financialProfile = :financialProfile or c.financialProfile is null)
            """)
    Optional<Category> findAvailableById(
            @Param("financialProfile") FinancialProfile financialProfile,
            @Param("categoryType") CategoryType categoryType,
            @Param("categoryId") Long categoryId
    );
}
