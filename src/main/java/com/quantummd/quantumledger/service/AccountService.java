package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.AccountType;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.User;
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
        User user = findUser(channel, externalId);
        String normalizedAlias = requireAlias(alias);

        if (accountRepository.existsByUserAndAlias(user, normalizedAlias)) {
            throw new IllegalArgumentException("Ya existe una cuenta con alias: " + normalizedAlias);
        }

        Account account = new Account();
        account.setUser(user);
        account.setAlias(normalizedAlias);
        account.setAccountType(requireAccountType(accountType));
        account.setLastFourDigits(lastFourDigits);
        account.setCreditLimit(creditLimit);
        account.setActive(true);

        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public List<Account> listActiveAccounts(Channel channel, String externalId) {
        User user = findUser(channel, externalId);

        return accountRepository.findByUserAndActiveTrueOrderByAliasAsc(user);
    }

    @Transactional
    public Account deactivateAccount(Channel channel, String externalId, String alias) {
        User user = findUser(channel, externalId);
        String normalizedAlias = requireAlias(alias);
        Account account = accountRepository.findByUserAndAlias(user, normalizedAlias)
                .orElseThrow(() -> new IllegalArgumentException("No existe una cuenta con alias: " + normalizedAlias));

        account.setActive(false);

        return account;
    }

    private User findUser(Channel channel, String externalId) {
        UserChannelIdentity identity = channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .orElseThrow(() -> new IllegalArgumentException("Primero debes iniciar con /start."));

        return identity.getUser();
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
