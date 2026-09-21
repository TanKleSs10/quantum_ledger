package com.quantummd.quantumledger.usecase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.AccountType;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.AccountService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
public class AccountUseCase {
    private static final Logger log = LoggerFactory.getLogger(AccountUseCase.class);
    private final FinancialAccessGuard financialAccessGuard;
    private final AccountService accountService;

    public AccountUseCase(
            FinancialAccessGuard financialAccessGuard,
            AccountService accountService
    ) {
        this.financialAccessGuard = financialAccessGuard;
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
        log.debug("event=account_create outcome=started channel={}", channel);
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        return accountService.createAccount(
                context.profile(),
                alias,
                accountType,
                lastFourDigits,
                creditLimit
        );
    }

    @Transactional(readOnly = true)
    public List<Account> listActiveAccounts(Channel channel, String externalId) {
        log.debug("event=account_list outcome=started channel={}", channel);
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        return accountService.listActiveAccounts(context.profile());
    }

    @Transactional
    public Account deactivateAccount(Channel channel, String externalId, String alias) {
        log.debug("event=account_deactivate outcome=started channel={}", channel);
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        return accountService.deactivateAccount(context.profile(), alias);
    }
}
