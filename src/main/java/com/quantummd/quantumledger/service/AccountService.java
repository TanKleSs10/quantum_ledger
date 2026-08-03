package com.quantummd.quantumledger.service;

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
        System.out.println("[AccountService] create account started: profileId="
                + profile.getId()
                + ", alias='" + alias + "'");
        String normalizedAlias = requireAlias(alias);

        if (accountRepository.existsByFinancialProfileAndAlias(profile, normalizedAlias)) {
            System.out.println("[AccountService] duplicate account alias: profileId="
                    + profile.getId()
                    + ", alias='" + normalizedAlias + "'");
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
        System.out.println("[AccountService] account saved: accountId="
                + savedAccount.getId()
                + ", profileId=" + profile.getId()
                + ", alias='" + savedAccount.getAlias() + "'");
        return savedAccount;
    }

    @Transactional
    public Account ensureDefaultCashAccount(FinancialProfile profile) {
        String normalizedAlias = requireAlias(DEFAULT_CASH_ALIAS);
        return accountRepository.findByFinancialProfileAndAlias(profile, normalizedAlias)
                .orElseGet(() -> {
                    System.out.println("[AccountService] creating default cash account: profileId="
                            + profile.getId());
                    return createAccount(profile, DEFAULT_CASH_ALIAS, AccountType.EFECTIVO, null, null);
                });
    }

    @Transactional(readOnly = true)
    public List<Account> listActiveAccounts(FinancialProfile profile) {
        System.out.println("[AccountService] list active accounts started: profileId=" + profile.getId());
        List<Account> accounts = accountRepository.findByFinancialProfileAndActiveTrueOrderByAliasAsc(profile);
        System.out.println("[AccountService] active accounts found="
                + accounts.size()
                + ", profileId=" + profile.getId());
        return accounts;
    }

    @Transactional
    public Account deactivateAccount(FinancialProfile profile, String alias) {
        System.out.println("[AccountService] deactivate account started: profileId="
                + profile.getId()
                + ", alias='" + alias + "'");
        String normalizedAlias = requireAlias(alias);
        Account account = accountRepository.findByFinancialProfileAndAlias(profile, normalizedAlias)
                .orElseThrow(() -> new IllegalArgumentException("No existe una cuenta con alias: " + normalizedAlias));

        account.setActive(false);
        System.out.println("[AccountService] account deactivated: accountId="
                + account.getId()
                + ", profileId=" + profile.getId()
                + ", alias='" + normalizedAlias + "'");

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
