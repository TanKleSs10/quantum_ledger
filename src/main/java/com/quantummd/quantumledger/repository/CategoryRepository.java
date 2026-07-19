package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByUserIsNullAndNameIgnoreCase(String name);

    @Query("""
            select c
            from Category c
            where c.user is null or c.user = :user
            order by c.defaultCategory desc, c.name asc
            """)
    List<Category> findAvailableForUser(@Param("user") User user);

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
}
