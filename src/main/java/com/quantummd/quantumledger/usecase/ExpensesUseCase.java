package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseListResponse;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpensePeriod;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.service.ExpensesService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ExpensesUseCase {
    private final FinancialAccessGuard financialAccessGuard;
    private final ExpensesService expensesService;

    public ExpensesUseCase(
            FinancialAccessGuard financialAccessGuard,
            ExpensesService expensesService
    ) {
        this.financialAccessGuard = financialAccessGuard;
        this.expensesService = expensesService;
    }

    @Transactional(readOnly = true)
    public ExpenseListResponse listCurrentPeriodExpenses(Channel channel, String externalId, Integer limit) {
        System.out.println("[ExpensesUseCase] list current period expenses started: channel="
                + channel
                + ", externalId=" + externalId
                + ", limit=" + limit);
        AuthorizedFinancialContext context =
                financialAccessGuard.requireAuthorizedProfile(channel, externalId);
        FinancialProfile profile = context.profile();
        ExpensePeriod period = expensesService.currentPeriod(profile);
        return expensesService.listExpensesByPeriod(profile, period, limit);
    }
}
