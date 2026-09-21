package com.quantummd.quantumledger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.AccountType;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.repository.AccountRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class AccountService {
    private static final Logger log = LoggerFactory.getLogger(AccountService.class);
    private static final String DEFAULT_CASH_ALIAS = "Efectivo";
    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Account createAccount(
            FinancialProfile profile,
            String alias,
            AccountType accountType,
            String lastFourDigits,
            BigDecimal creditLimit
    ) {
        log.debug("event=account_persist outcome=started profileId={}", profile.getId());
        String normalizedAlias = requireAlias(alias);

        if (accountRepository.existsByFinancialProfileAndAlias(profile, normalizedAlias)) {
            log.warn("event=account_persist outcome=duplicate_alias profileId={}", profile.getId());
            throw new IllegalArgumentException("Ya existe una cuenta con alias: " + normalizedAlias);
        }

        Account account = new Account();
        account.setFinancialProfile(profile);
        account.setAlias(normalizedAlias);
        account.setAccountType(requireAccountType(accountType));
        account.setLastFourDigits(lastFourDigits);
        account.setCreditLimit(creditLimit);
        account.setActive(true);

        Account savedAccount = accountRepository.save(account);
        log.info("event=account_persist outcome=created accountId={} profileId={}",
                savedAccount.getId(), profile.getId());
        return savedAccount;
    }

    @Transactional
    public Account ensureDefaultCashAccount(FinancialProfile profile) {
        String normalizedAlias = requireAlias(DEFAULT_CASH_ALIAS);
        return accountRepository.findByFinancialProfileAndAlias(profile, normalizedAlias)
                .orElseGet(() -> {
                    log.info("event=default_cash_account outcome=creating profileId={}", profile.getId());
                    return createAccount(profile, DEFAULT_CASH_ALIAS, AccountType.EFECTIVO, null, null);
                });
    }

    @Transactional(readOnly = true)
    public List<Account> listActiveAccounts(FinancialProfile profile) {
        log.debug("event=account_query outcome=started profileId={}", profile.getId());
        List<Account> accounts = accountRepository.findByFinancialProfileAndActiveTrueOrderByAliasAsc(profile);
        log.debug("event=account_query outcome=success profileId={} count={}",
                profile.getId(), accounts.size());
        return accounts;
    }

    @Transactional
    public Account deactivateAccount(FinancialProfile profile, String alias) {
        log.debug("event=account_deactivate outcome=started profileId={}", profile.getId());
        String normalizedAlias = requireAlias(alias);
        Account account = accountRepository.findByFinancialProfileAndAlias(profile, normalizedAlias)
                .orElseThrow(() -> new IllegalArgumentException("No existe una cuenta con alias: " + normalizedAlias));

        account.setActive(false);
        log.info("event=account_deactivate outcome=success accountId={} profileId={}",
                account.getId(), profile.getId());

        return account;
    }

    @Transactional(readOnly = true)
    public Optional<Account> findByAlias(FinancialProfile profile, String alias) {
        return accountRepository.findByFinancialProfileAndAliasAndActiveTrue(profile, requireAlias(alias));
    }

    private String requireAlias(String alias) {
        String normalizedAlias = TextNormalizers.matchingKeyword(alias);
        if (normalizedAlias == null) {
            throw new IllegalArgumentException("El alias de la cuenta es obligatorio.");
        }

        return normalizedAlias;
    }

    private AccountType requireAccountType(AccountType accountType) {
        if (accountType == null) {
            throw new IllegalArgumentException("El tipo de cuenta es obligatorio.");
        }

        return accountType;
    }
}
