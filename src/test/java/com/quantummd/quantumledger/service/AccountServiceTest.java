package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.AccountType;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.AccountRepository;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountServiceTest {

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final UserChannelIdentityRepository channelIdentityRepository = mock(UserChannelIdentityRepository.class);
    private final AccountService accountService = new AccountService(accountRepository, channelIdentityRepository);

    @Test
    void createAccountPersistsAccountForChannelUser() {
        FinancialProfile profile = profileFor(new User());
        when(channelIdentityRepository.findByChannelAndExternalId(Channel.TELEGRAM, "123"))
                .thenReturn(Optional.of(identityFor(profile)));
        when(accountRepository.existsByFinancialProfileAndAlias(profile, "nu tdc")).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Account account = accountService.createAccount(
                Channel.TELEGRAM,
                "123",
                "NU TDC",
                AccountType.CREDITO,
                "1234",
                BigDecimal.valueOf(10000)
        );

        assertThat(account.getFinancialProfile()).isSameAs(profile);
        assertThat(account.getAlias()).isEqualTo("nu tdc");
        assertThat(account.getAccountType()).isEqualTo(AccountType.CREDITO);
        assertThat(account.getLastFourDigits()).isEqualTo("1234");
        assertThat(account.getCreditLimit()).isEqualByComparingTo("10000");
        assertThat(account.isActive()).isTrue();
        verify(accountRepository).save(account);
    }

    @Test
    void createAccountRejectsDuplicatedAliasForSameUser() {
        FinancialProfile profile = profileFor(new User());
        when(channelIdentityRepository.findByChannelAndExternalId(Channel.TELEGRAM, "123"))
                .thenReturn(Optional.of(identityFor(profile)));
        when(accountRepository.existsByFinancialProfileAndAlias(profile, "efectivo")).thenReturn(true);

        assertThatThrownBy(() -> accountService.createAccount(
                Channel.TELEGRAM,
                "123",
                "Efectivo",
                AccountType.EFECTIVO,
                null,
                null
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Ya existe una cuenta con alias: efectivo");
    }

    @Test
    void listActiveAccountsReturnsOnlyActiveAccountsForChannelUser() {
        FinancialProfile profile = profileFor(new User());
        Account account = new Account();
        account.setAlias("efectivo");
        when(channelIdentityRepository.findByChannelAndExternalId(Channel.TELEGRAM, "123"))
                .thenReturn(Optional.of(identityFor(profile)));
        when(accountRepository.findByFinancialProfileAndActiveTrueOrderByAliasAsc(profile)).thenReturn(List.of(account));

        List<Account> accounts = accountService.listActiveAccounts(Channel.TELEGRAM, "123");

        assertThat(accounts).containsExactly(account);
    }

    @Test
    void deactivateAccountMarksAccountInactive() {
        FinancialProfile profile = profileFor(new User());
        Account account = new Account();
        account.setAlias("bbva");
        account.setActive(true);
        when(channelIdentityRepository.findByChannelAndExternalId(Channel.TELEGRAM, "123"))
                .thenReturn(Optional.of(identityFor(profile)));
        when(accountRepository.findByFinancialProfileAndAlias(profile, "bbva")).thenReturn(Optional.of(account));

        Account deactivated = accountService.deactivateAccount(Channel.TELEGRAM, "123", "BBVA");

        assertThat(deactivated).isSameAs(account);
        assertThat(account.isActive()).isFalse();
    }

    private FinancialProfile profileFor(User user) {
        FinancialProfile profile = new FinancialProfile();
        profile.setUser(user);

        return profile;
    }

    private UserChannelIdentity identityFor(FinancialProfile profile) {
        UserChannelIdentity identity = new UserChannelIdentity();
        identity.setUser(profile.getUser());
        identity.setActiveProfile(profile);
        identity.setChannel(Channel.TELEGRAM);
        identity.setExternalId("123");

        return identity;
    }
}
