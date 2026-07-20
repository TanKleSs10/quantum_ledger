package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.ProfileDTOs.ProfileResponse;
import com.quantummd.quantumledger.dto.ProfileDTOs.ProfileUpdate;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.PendingAction;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.FinancialProfileRepository;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.service.ProfileService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class ProfileUseCase {
    private final UserChannelIdentityRepository channelIdentityRepository;
    private final FinancialProfileRepository financialProfileRepository;
    private final ProfileService profileService;

    public ProfileUseCase(
            UserChannelIdentityRepository channelIdentityRepository,
            FinancialProfileRepository financialProfileRepository,
            ProfileService profileService
    ) {
        this.channelIdentityRepository = channelIdentityRepository;
        this.financialProfileRepository = financialProfileRepository;
        this.profileService = profileService;
    }

    @Transactional(readOnly = true)
    public boolean hasPendingInitialSetup(Channel channel, String externalId) {
        System.out.println("[ProfileUseCase] checking pending initial setup: channel="
                + channel
                + ", externalId=" + externalId);
        return channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .map(identity -> identity.getPendingAction() == PendingAction.INITIAL_PROFILE_SETUP)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Channel channel, String externalId) {
        System.out.println("[ProfileUseCase] get profile started: channel="
                + channel
                + ", externalId=" + externalId);
        return profileService.getProfile(findActiveProfile(channel, externalId));
    }

    @Transactional
    public void updateProfile(Channel channel, String externalId, ProfileUpdate update) {
        System.out.println("[ProfileUseCase] update profile started: channel="
                + channel
                + ", externalId=" + externalId);
        profileService.updateProfile(findActiveProfile(channel, externalId), update);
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
        UserChannelIdentity identity = findIdentity(channel, externalId);
        FinancialProfile profile = findActiveProfile(identity);
        profileService.updateProfile(profile, new ProfileUpdate(
                name,
                periodStartDay,
                monthlyBudget,
                savingsFloor
        ));
        identity.setPendingAction(null);
        System.out.println("[ProfileUseCase] initial profile configured: profileId=" + profile.getId());
    }

    private FinancialProfile findActiveProfile(Channel channel, String externalId) {
        return findActiveProfile(findIdentity(channel, externalId));
    }

    private FinancialProfile findActiveProfile(UserChannelIdentity identity) {
        FinancialProfile profile = identity.getActiveProfile();
        if (profile == null) {
            throw new IllegalArgumentException("Primero debes iniciar con /start.");
        }

        return financialProfileRepository.findByIdAndUser(profile.getId(), identity.getUser())
                .orElseThrow(() -> new IllegalArgumentException("El perfil financiero activo no está autorizado para este usuario."));
    }

    private UserChannelIdentity findIdentity(Channel channel, String externalId) {
        return channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .orElseThrow(() -> new IllegalArgumentException("Primero debes iniciar con /start."));
    }
}
