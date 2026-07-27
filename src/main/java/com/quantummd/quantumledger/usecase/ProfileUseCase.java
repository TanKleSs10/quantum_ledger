package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.ProfileDTOs.ProfileResponse;
import com.quantummd.quantumledger.dto.ProfileDTOs.ProfileUpdate;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.PendingAction;
import com.quantummd.quantumledger.service.ProfileService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class ProfileUseCase {
    private final FinancialAccessGuard financialAccessGuard;
    private final ProfileService profileService;

    public ProfileUseCase(
            FinancialAccessGuard financialAccessGuard,
            ProfileService profileService
    ) {
        this.financialAccessGuard = financialAccessGuard;
        this.profileService = profileService;
    }

    @Transactional(readOnly = true)
    public boolean hasPendingInitialSetup(Channel channel, String externalId) {
        System.out.println("[ProfileUseCase] checking pending initial setup: channel="
                + channel
                + ", externalId=" + externalId);
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        return context.identity().getPendingAction() == PendingAction.INITIAL_PROFILE_SETUP;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Channel channel, String externalId) {
        System.out.println("[ProfileUseCase] get profile started: channel="
                + channel
                + ", externalId=" + externalId);
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        return profileService.getProfile(context.profile());
    }

    @Transactional
    public void updateProfile(Channel channel, String externalId, ProfileUpdate update) {
        System.out.println("[ProfileUseCase] update profile started: channel="
                + channel
                + ", externalId=" + externalId);
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        profileService.updateProfile(context.profile(), update);
    }

    @Transactional
    public void configureInitialProfile(
            Channel channel,
            String externalId,
            String name,
            Integer periodStartDay,
            BigDecimal monthlyBudget,
            BigDecimal savingsFloor
    ) {
        System.out.println("[ProfileUseCase] configure initial profile started: channel="
                + channel
                + ", externalId=" + externalId);
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        profileService.updateProfile(context.profile(), new ProfileUpdate(
                name,
                periodStartDay,
                monthlyBudget,
                savingsFloor
        ));
        context.identity().setPendingAction(null);
        System.out.println("[ProfileUseCase] initial profile configured: profileId="
                + context.profile().getId());
    }
}
