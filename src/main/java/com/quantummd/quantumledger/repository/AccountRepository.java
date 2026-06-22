package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, Long> {
}
