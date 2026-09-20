package com.quantummd.quantumledger.usecase;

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
        System.out.println("[LoginOrRegisterUseCase] loginOrRegister started: channel="
                + channel);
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
            System.out.println("[LoginOrRegisterUseCase] channel identity not authorized: status="
                    + authorizationStatus);
            return new LoginResult(identity.getUser(), false, authorizationStatus);
        }

        if (ensureActiveProfile(identity)) {
            loginService.saveIdentity(identity);
        }
        System.out.println("[LoginOrRegisterUseCase] existing user found: userId=" + identity.getUser().getId());
        return new LoginResult(identity.getUser(), false, AuthorizationStatus.AUTHORIZED);
    }

    private LoginResult registerNew(Channel channel, String externalId) {
        System.out.println("[LoginOrRegisterUseCase] registering new user for channel identity");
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
        System.out.println("[LoginOrRegisterUseCase] active financial profile assigned: profileId="
                + profile.getId());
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
