package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.AccountType;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.AccountRepository;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountService {
    private final AccountRepository accountRepository;
    private final UserChannelIdentityRepository channelIdentityRepository;

    public AccountService(
            AccountRepository accountRepository,
            UserChannelIdentityRepository channelIdentityRepository
    ) {
        this.accountRepository = accountRepository;
        this.channelIdentityRepository = channelIdentityRepository;
    }

    @Transactional
    public Account createAccount(
            Channel channel,
            String externalId,
            String alias,
            AccountType accountType,
            String lastFourDigits,
            BigDecimal creditLimit
    ) {
        System.out.println("[AccountService] create account started: channel="
                + channel
                + ", externalId=" + externalId
                + ", alias='" + alias + "'");
        FinancialProfile profile = findActiveProfile(channel, externalId);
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

    @Transactional(readOnly = true)
    public List<Account> listActiveAccounts(Channel channel, String externalId) {
        System.out.println("[AccountService] list active accounts started: channel="
                + channel
                + ", externalId=" + externalId);
        FinancialProfile profile = findActiveProfile(channel, externalId);

        List<Account> accounts = accountRepository.findByFinancialProfileAndActiveTrueOrderByAliasAsc(profile);
        System.out.println("[AccountService] active accounts found="
                + accounts.size()
                + ", profileId=" + profile.getId());
        return accounts;
    }

    @Transactional
    public Account deactivateAccount(Channel channel, String externalId, String alias) {
        System.out.println("[AccountService] deactivate account started: channel="
                + channel
                + ", externalId=" + externalId
                + ", alias='" + alias + "'");
        FinancialProfile profile = findActiveProfile(channel, externalId);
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

    private FinancialProfile findActiveProfile(Channel channel, String externalId) {
        System.out.println("[AccountService] finding active profile: channel="
                + channel
                + ", externalId=" + externalId);
        UserChannelIdentity identity = channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .orElseThrow(() -> new IllegalArgumentException("Primero debes iniciar con /start."));
        FinancialProfile profile = identity.getActiveProfile();
        if (profile == null) {
            throw new IllegalArgumentException("Primero debes iniciar con /start.");
        }

        System.out.println("[AccountService] active profile found: profileId=" + profile.getId());
        return profile;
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
