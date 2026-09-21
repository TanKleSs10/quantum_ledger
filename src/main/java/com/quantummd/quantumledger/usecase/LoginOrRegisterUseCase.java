package com.quantummd.quantumledger.usecase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.AuthDTOs.LoginResult;
import com.quantummd.quantumledger.entity.AuthorizationStatus;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.PendingAction;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.service.LoginService;
import com.quantummd.quantumledger.service.AccountService;
import com.quantummd.quantumledger.service.access.RegistrationAccessPolicy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class LoginOrRegisterUseCase {
    private static final Logger log = LoggerFactory.getLogger(LoginOrRegisterUseCase.class);
    private static final String DEFAULT_PROFILE_NAME = "Mis finanzas";
    private static final int DEFAULT_PERIOD_START_DAY = 15;

    private final LoginService loginService;
    private final AccountService accountService;
    private final RegistrationAccessPolicy registrationAccessPolicy;

    public LoginOrRegisterUseCase(
            LoginService loginService,
            AccountService accountService,
            RegistrationAccessPolicy registrationAccessPolicy
    ) {
        this.loginService = loginService;
        this.accountService = accountService;
        this.registrationAccessPolicy = registrationAccessPolicy;
    }

    @Transactional
    public LoginResult loginOrRegister(Channel channel, String externalId) {
        log.debug("event=login outcome=started channel={}", channel);
        return loginService.findIdentity(channel, externalId)
                .map(this::loginExisting)
                .orElseGet(() -> registerNew(channel, externalId));
    }

    private LoginResult loginExisting(UserChannelIdentity identity) {
        AuthorizationStatus authorizationStatus = identity.getAuthorizationStatus();
        if (authorizationStatus == null) {
            authorizationStatus = AuthorizationStatus.PENDING;
        }

        if (authorizationStatus == AuthorizationStatus.PENDING
                && registrationAccessPolicy.canAuthorize(identity.getChannel(), identity.getExternalId())) {
            authorize(identity);
            ensureActiveProfile(identity);
            loginService.saveIdentity(identity);
            return new LoginResult(identity.getUser(), false, AuthorizationStatus.AUTHORIZED);
        }

        if (authorizationStatus != AuthorizationStatus.AUTHORIZED) {
            log.warn("event=authorization outcome=rejected channel={} status={}",
                    identity.getChannel(), authorizationStatus);
            return new LoginResult(identity.getUser(), false, authorizationStatus);
        }

        if (ensureActiveProfile(identity)) {
            loginService.saveIdentity(identity);
        }
        log.info("event=login outcome=success channel={} existingUser=true userId={}",
                identity.getChannel(), identity.getUser().getId());
        return new LoginResult(identity.getUser(), false, AuthorizationStatus.AUTHORIZED);
    }

    private LoginResult registerNew(Channel channel, String externalId) {
        log.info("event=registration outcome=started channel={}", channel);
        User user = loginService.saveUser(new User());

        UserChannelIdentity identity = new UserChannelIdentity();
        identity.setUser(user);
        identity.setChannel(channel);
        identity.setExternalId(externalId);

        if (!registrationAccessPolicy.canAuthorize(channel, externalId)) {
            identity.setAuthorizationStatus(AuthorizationStatus.PENDING);
            loginService.saveIdentity(identity);
            return new LoginResult(user, true, AuthorizationStatus.PENDING);
        }

        FinancialProfile defaultProfile = createDefaultProfile(user);
        accountService.ensureDefaultCashAccount(defaultProfile);
        identity.setActiveProfile(defaultProfile);
        authorize(identity);
        loginService.saveIdentity(identity);

        return new LoginResult(user, true, AuthorizationStatus.AUTHORIZED);
    }

    private void authorize(UserChannelIdentity identity) {
        identity.setAuthorizationStatus(AuthorizationStatus.AUTHORIZED);
        identity.setAuthorizedAt(LocalDateTime.now());
        identity.setPendingAction(PendingAction.INITIAL_PROFILE_SETUP);
    }

    private boolean ensureActiveProfile(UserChannelIdentity identity) {
        FinancialProfile activeProfile = identity.getActiveProfile();
        if (activeProfile != null
                && activeProfile.getId() != null
                && loginService.findOwnedActiveProfile(activeProfile.getId(), identity.getUser()).isPresent()) {
            accountService.ensureDefaultCashAccount(activeProfile);
            return false;
        }

        List<FinancialProfile> activeProfiles = loginService.findActiveProfiles(identity.getUser());
        FinancialProfile profile = activeProfiles.isEmpty()
                ? createDefaultProfile(identity.getUser())
                : activeProfiles.getFirst();

        identity.setActiveProfile(profile);
        accountService.ensureDefaultCashAccount(profile);
        log.info("event=financial_profile_assigned outcome=success profileId={}", profile.getId());
        return true;
    }

    private FinancialProfile createDefaultProfile(User user) {
        FinancialProfile profile = new FinancialProfile();
        profile.setUser(user);
        profile.setName(DEFAULT_PROFILE_NAME);
        profile.setPeriodStartDay(DEFAULT_PERIOD_START_DAY);
        profile.setMonthlyBudget(BigDecimal.ZERO);
        profile.setSavingsFloor(BigDecimal.ZERO);
        return loginService.saveProfile(profile);
    }
}
