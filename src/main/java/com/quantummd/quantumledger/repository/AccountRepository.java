package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    List<Account> findByUserAndActiveTrueOrderByAliasAsc(User user);

    Optional<Account> findByUserAndAlias(User user, String alias);

    boolean existsByUserAndAlias(User user, String alias);
}
