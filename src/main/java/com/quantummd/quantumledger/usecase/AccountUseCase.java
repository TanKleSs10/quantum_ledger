package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.AccountType;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.service.AccountService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
public class AccountUseCase {
    private final UserChannelIdentityRepository channelIdentityRepository;
    private final AccountService accountService;

    public AccountUseCase(
            UserChannelIdentityRepository channelIdentityRepository,
            AccountService accountService
    ) {
        this.channelIdentityRepository = channelIdentityRepository;
        this.accountService = accountService;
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
        System.out.println("[AccountUseCase] create account started: channel="
                + channel
                + ", externalId=" + externalId
                + ", alias='" + alias + "'");
        return accountService.createAccount(
                findActiveProfile(channel, externalId),
                alias,
                accountType,
                lastFourDigits,
                creditLimit
        );
    }

    @Transactional(readOnly = true)
    public List<Account> listActiveAccounts(Channel channel, String externalId) {
        System.out.println("[AccountUseCase] list active accounts started: channel="
                + channel
                + ", externalId=" + externalId);
        return accountService.listActiveAccounts(findActiveProfile(channel, externalId));
    }

    @Transactional
    public Account deactivateAccount(Channel channel, String externalId, String alias) {
        System.out.println("[AccountUseCase] deactivate account started: channel="
                + channel
                + ", externalId=" + externalId
                + ", alias='" + alias + "'");
        return accountService.deactivateAccount(findActiveProfile(channel, externalId), alias);
    }

    private FinancialProfile findActiveProfile(Channel channel, String externalId) {
        UserChannelIdentity identity = channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .orElseThrow(() -> new IllegalArgumentException("Primero debes iniciar con /start."));
        FinancialProfile profile = identity.getActiveProfile();
        if (profile == null) {
            throw new IllegalArgumentException("Primero debes iniciar con /start.");
        }

        System.out.println("[AccountUseCase] active profile found: profileId=" + profile.getId());
        return profile;
    }
}
