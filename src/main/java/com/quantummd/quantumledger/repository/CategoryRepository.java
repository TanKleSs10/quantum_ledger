package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}
