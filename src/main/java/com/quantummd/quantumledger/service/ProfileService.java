package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.PendingAction;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.FinancialProfileRepository;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class ProfileService {
    private final FinancialProfileRepository financialProfileRepository;
    private final UserChannelIdentityRepository channelIdentityRepository;

    public ProfileService(
            FinancialProfileRepository financialProfileRepository,
            UserChannelIdentityRepository channelIdentityRepository
    ) {
        this.financialProfileRepository = financialProfileRepository;
        this.channelIdentityRepository = channelIdentityRepository;
    }

    @Transactional(readOnly = true)
    public boolean hasPendingInitialSetup(Channel channel, String externalId) {
        System.out.println("[ProfileService] checking pending initial setup: channel="
                + channel
                + ", externalId=" + externalId);
        return channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .map(identity -> identity.getPendingAction() == PendingAction.INITIAL_PROFILE_SETUP)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Channel channel, String externalId) {
        System.out.println("[ProfileService] getting financial profile: channel="
                + channel
                + ", externalId=" + externalId);
        FinancialProfile profile = findActiveProfile(channel, externalId);
        System.out.println("[ProfileService] financial profile found: profileId=" + profile.getId());
        return entityToObject(profile);
    }

    private ProfileResponse entityToObject(FinancialProfile profile) {
        return new ProfileResponse(
                profile.getName(),
                profile.getPeriodStartDay(),
                profile.getMonthlyBudget(),
                profile.getSavingsFloor()
        );
    }

    @Transactional
    public void updateProfile(Channel channel, String externalId, ProfileUpdate update) {
        System.out.println("[ProfileService] updating profile: channel="
                + channel
                + ", externalId=" + externalId);
        UserChannelIdentity identity = findIdentity(channel, externalId);
        FinancialProfile profile = findActiveProfile(identity);

        updateProfile(profile, update);
        System.out.println("[ProfileService] profile updated: profileId=" + profile.getId());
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
        System.out.println("[ProfileService] configuring initial profile: channel="
                + channel
                + ", externalId=" + externalId);
        UserChannelIdentity identity = findIdentity(channel, externalId);
        FinancialProfile profile = findActiveProfile(identity);

        updateProfile(profile, new ProfileUpdate(
                name,
                periodStartDay,
                monthlyBudget,
                savingsFloor
        ));
        identity.setPendingAction(null);
        System.out.println("[ProfileService] initial profile configured: profileId=" + profile.getId());
    }

    private void updateProfile(FinancialProfile profile, ProfileUpdate update) {
        if (update.name() != null) {
            profile.setName(requireName(update.name()));
        }

        if (update.periodStartDay() != null) {
            profile.setPeriodStartDay(requirePeriodStartDay(update.periodStartDay()));
        }

        if (update.monthlyBudget() != null) {
            profile.setMonthlyBudget(requireNonNegative(update.monthlyBudget(), "El presupuesto mensual debe ser mayor o igual a cero."));
        }

        if (update.savingsFloor() != null) {
            profile.setSavingsFloor(requireNonNegative(update.savingsFloor(), "El ahorro debe ser mayor o igual a cero."));
        }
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
        System.out.println("[ProfileService] finding channel identity: channel="
                + channel
                + ", externalId=" + externalId);
        return channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .orElseThrow(() -> new IllegalArgumentException("Primero debes iniciar con /start."));
    }

    private String requireName(String name) {
        String cleanedName = TextNormalizers.trimmedOriginal(name);
        if (cleanedName == null) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }

        return cleanedName;
    }

    private Integer requirePeriodStartDay(Integer periodStartDay) {
        if (periodStartDay == null || periodStartDay < 1 || periodStartDay > 31) {
            throw new IllegalArgumentException("El día de corte debe estar entre 1 y 31.");
        }

        return periodStartDay;
    }

    private BigDecimal requireNonNegative(BigDecimal value, String message) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(message);
        }

        return value;
    }

    public record ProfileResponse(
            String name,
            Integer periodStartDay,
            BigDecimal monthlyBudget,
            BigDecimal savingsFloor
    ) {
    }

    public record ProfileUpdate(
            String name,
            Integer periodStartDay,
            BigDecimal monthlyBudget,
            BigDecimal savingsFloor
    ) {
    }
}
