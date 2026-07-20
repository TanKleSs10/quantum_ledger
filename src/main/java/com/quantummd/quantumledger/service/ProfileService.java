package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.ProfileDTOs.ProfileResponse;
import com.quantummd.quantumledger.dto.ProfileDTOs.ProfileUpdate;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class ProfileService {
    @Transactional(readOnly = true)
    public ProfileResponse getProfile(FinancialProfile profile) {
        System.out.println("[ProfileService] getting financial profile: profileId=" + profile.getId());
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
    public void updateProfile(FinancialProfile profile, ProfileUpdate update) {
        System.out.println("[ProfileService] updating profile: profileId=" + profile.getId());
        applyUpdate(profile, update);
        System.out.println("[ProfileService] profile updated: profileId=" + profile.getId());
    }

    private void applyUpdate(FinancialProfile profile, ProfileUpdate update) {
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
