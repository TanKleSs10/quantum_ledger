package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.FinancialProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    List<Account> findByFinancialProfileAndActiveTrueOrderByAliasAsc(FinancialProfile financialProfile);

    Optional<Account> findByIdAndFinancialProfile(Long id, FinancialProfile financialProfile);

    Optional<Account> findByFinancialProfileAndAliasAndActiveTrue(
            FinancialProfile financialProfile,
            String alias
    );

    Optional<Account> findByFinancialProfileAndAlias(FinancialProfile financialProfile, String alias);

    boolean existsByFinancialProfileAndAlias(FinancialProfile financialProfile, String alias);
}
