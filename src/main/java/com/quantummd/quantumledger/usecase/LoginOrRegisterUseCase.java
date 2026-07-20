package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.LoginResult;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.PendingAction;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.service.LoginService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LoginOrRegisterUseCase {
    private final LoginService loginService;

    public LoginOrRegisterUseCase(LoginService loginService) {
        this.loginService = loginService;
    }

    @Transactional
    public LoginResult loginOrRegister(Channel channel, String externalId) {
        System.out.println("[LoginOrRegisterUseCase] loginOrRegister started: channel="
                + channel
                + ", externalId=" + externalId);
        return loginService.findIdentity(channel, externalId)
                .map(identity -> loginExisting(identity))
                .orElseGet(() -> registerNew(channel, externalId));
    }

    private LoginResult loginExisting(UserChannelIdentity identity) {
        ensureActiveProfile(identity);
        System.out.println("[LoginOrRegisterUseCase] existing user found: userId=" + identity.getUser().getId());
        return new LoginResult(identity.getUser(), false);
    }

    private LoginResult registerNew(Channel channel, String externalId) {
        System.out.println("[LoginOrRegisterUseCase] registering new user for channel identity");
        User user = loginService.createUser();
        FinancialProfile defaultProfile = loginService.createDefaultProfile(user);
        loginService.createIdentity(
                user,
                defaultProfile,
                channel,
                externalId,
                PendingAction.INITIAL_PROFILE_SETUP
        );
        return new LoginResult(user, true);
    }

    private void ensureActiveProfile(UserChannelIdentity identity) {
        if (identity.getActiveProfile() != null) {
            return;
        }

        FinancialProfile defaultProfile = loginService.findFirstActiveProfile(identity.getUser())
                .orElseGet(() -> loginService.createDefaultProfile(identity.getUser()));
        loginService.assignActiveProfile(identity, defaultProfile);
    }
}
