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
        return channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .map(identity -> identity.getPendingAction() == PendingAction.INITIAL_PROFILE_SETUP)
                .orElse(false);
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
        UserChannelIdentity identity = findIdentity(channel, externalId);
        User user = identity.getUser();

        user.setName(requireName(name));
        user.setPeriodStartDay(requirePeriodStartDay(periodStartDay));
        user.setMonthlyBudget(requireNonNegative(monthlyBudget, "El presupuesto mensual debe ser mayor o igual a cero."));
        user.setSavingsFloor(requireNonNegative(savingsFloor, "El ahorro debe ser mayor o igual a cero."));
        identity.setPendingAction(null);
    }

    private UserChannelIdentity findIdentity(Channel channel, String externalId) {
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
}
