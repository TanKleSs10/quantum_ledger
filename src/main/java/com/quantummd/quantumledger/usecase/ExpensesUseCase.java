package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseListResponse;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpensePeriod;
import com.quantummd.quantumledger.dto.ExpenseDTOs.SummaryData;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.service.ExpensesService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ExpensesUseCase {
    private final UserChannelIdentityRepository channelIdentityRepository;
    private final ExpensesService expensesService;

    public ExpensesUseCase(
            UserChannelIdentityRepository channelIdentityRepository,
            ExpensesService expensesService
    ) {
        this.channelIdentityRepository = channelIdentityRepository;
        this.expensesService = expensesService;
    }

    @Transactional(readOnly = true)
    public ExpenseListResponse listCurrentPeriodExpenses(Channel channel, String externalId, Integer limit) {
        System.out.println("[ExpensesUseCase] list current period expenses started: channel="
                + channel
                + ", externalId=" + externalId
                + ", limit=" + limit);
        FinancialProfile profile = findActiveProfile(channel, externalId);
        ExpensePeriod period = expensesService.currentPeriod(profile);
        return expensesService.listExpensesByPeriod(profile, period, limit);
    }

    @Transactional(readOnly = true)
    public SummaryData getCurrentPeriodSummaryData(Channel channel, String externalId) {
        System.out.println("[ExpensesUseCase] get current period summary data started: channel="
                + channel
                + ", externalId=" + externalId);
        FinancialProfile profile = findActiveProfile(channel, externalId);
        ExpensePeriod period = expensesService.currentPeriod(profile);
        ExpenseListResponse expenses = expensesService.listExpensesByPeriod(profile, period, null);
        return new SummaryData(profile.getMonthlyBudget(), profile.getSavingsFloor(), expenses);
    }

    private FinancialProfile findActiveProfile(Channel channel, String externalId) {
        UserChannelIdentity identity = channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .orElseThrow(() -> new IllegalArgumentException("Primero debes iniciar con /start."));
        FinancialProfile profile = identity.getActiveProfile();
        if (profile == null) {
            throw new IllegalArgumentException("Primero debes iniciar con /start.");
        }

        System.out.println("[ExpensesUseCase] active profile found: profileId=" + profile.getId());
        return profile;
    }
}
