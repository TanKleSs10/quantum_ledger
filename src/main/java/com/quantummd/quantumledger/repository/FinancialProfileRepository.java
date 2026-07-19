package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FinancialProfileRepository extends JpaRepository<FinancialProfile, Long> {
    Optional<FinancialProfile> findFirstByUserAndActiveTrueOrderByCreatedAtAsc(User user);

    Optional<FinancialProfile> findByIdAndUser(Long id, User user);
}
