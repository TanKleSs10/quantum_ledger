package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FinancialProfileRepository extends JpaRepository<FinancialProfile, Long> {
    @Deprecated
    Optional<FinancialProfile> findFirstByUserAndActiveTrueOrderByCreatedAtAsc(User user);

    Optional<FinancialProfile> findByIdAndUser(Long id, User user);

    Optional<FinancialProfile> findByIdAndUserAndActiveTrue(Long id, User user);

    Optional<FinancialProfile> findByUserAndNormalizedNameAndActiveTrue(User user, String normalizedName);

    List<FinancialProfile> findByUserAndActiveTrueOrderByNameAsc(User user);

    boolean existsByUserAndNormalizedNameAndActiveTrue(User user, String normalizedName);
}
