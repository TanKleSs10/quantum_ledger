package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.PendingAction;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class ProfileService {
    private final UserChannelIdentityRepository channelIdentityRepository;

    public ProfileService(UserChannelIdentityRepository channelIdentityRepository) {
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
        System.out.println("[ProfileService] getting profile user: channel="
                + channel
                + ", externalId=" + externalId);
        User user = findIdentity(channel, externalId).getUser();
        System.out.println("[ProfileService] profile user found: userId=" + user.getId());
        return entityToObject(user);
    }

    private ProfileResponse entityToObject(User user) {
        return new ProfileResponse(
                user.getName(),
                user.getPeriodStartDay(),
                user.getMonthlyBudget(),
                user.getSavingsFloor()
        );
    }

    @Transactional
    public void updateProfile(Channel channel, String externalId, ProfileUpdate update) {
        System.out.println("[ProfileService] updating profile: channel="
                + channel
                + ", externalId=" + externalId);
        UserChannelIdentity identity = findIdentity(channel, externalId);

        updateProfile(identity, update);
        System.out.println("[ProfileService] profile updated: userId=" + identity.getUser().getId());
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

        updateProfile(identity, new ProfileUpdate(
                name,
                periodStartDay,
                monthlyBudget,
                savingsFloor
        ));
        identity.setPendingAction(null);
        System.out.println("[ProfileService] initial profile configured: userId=" + identity.getUser().getId());
    }

    private void updateProfile(UserChannelIdentity identity, ProfileUpdate update) {
        User user = identity.getUser();

        if (update.name() != null) {
            user.setName(requireName(update.name()));
        }

        if (update.periodStartDay() != null) {
            user.setPeriodStartDay(requirePeriodStartDay(update.periodStartDay()));
        }

        if (update.monthlyBudget() != null) {
            user.setMonthlyBudget(requireNonNegative(update.monthlyBudget(), "El presupuesto mensual debe ser mayor o igual a cero."));
        }

        if (update.savingsFloor() != null) {
            user.setSavingsFloor(requireNonNegative(update.savingsFloor(), "El ahorro debe ser mayor o igual a cero."));
        }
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
