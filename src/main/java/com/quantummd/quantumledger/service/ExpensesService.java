package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.MovementRepository;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class ExpensesService {
    private final MovementRepository movementRepository;
    private final UserChannelIdentityRepository channelIdentityRepository;

    public ExpensesService(
            MovementRepository movementRepository,
            UserChannelIdentityRepository channelIdentityRepository
    ) {
        this.movementRepository = movementRepository;
        this.channelIdentityRepository = channelIdentityRepository;
    }

    @Transactional(readOnly = true)
    public ExpenseListResponse listExpensesByPeriod(
            FinancialProfile profile,
            ExpensePeriod period,
            Integer limit
    ) {
        Pageable pageable = limit == null ? Pageable.unpaged() : PageRequest.of(0, limit);
        System.out.println("[ExpensesService] list expenses by period: profileId="
                + profile.getId()
                + ", startDate=" + period.startDate()
                + ", endDate=" + period.endDate()
                + ", paged=" + pageable.isPaged());

        List<ExpenseResponse> expenses = movementRepository.findByFinancialProfileAndMovementTypeAndMovementDateBetweenOrderByMovementDateDescCreatedAtDesc(
                        profile,
                        MovementType.EXPENSE,
                        period.startDate(),
                        period.endDate(),
                        pageable
                )
                .stream()
                .map(this::entityToObject)
                .toList();

        System.out.println("[ExpensesService] expenses found=" + expenses.size());
        return new ExpenseListResponse(period, expenses);
    }

    public ExpensePeriod currentPeriod(FinancialProfile profile) {
        LocalDate today = LocalDate.now();
        int periodStartDay = requirePeriodStartDay(profile.getPeriodStartDay());
        LocalDate startDate = dateForPeriodStart(YearMonth.from(today), periodStartDay);

        if (today.isBefore(startDate)) {
            startDate = dateForPeriodStart(YearMonth.from(today).minusMonths(1), periodStartDay);
        }

        LocalDate nextStartDate = dateForPeriodStart(YearMonth.from(startDate).plusMonths(1), periodStartDay);
        return new ExpensePeriod(startDate, nextStartDate.minusDays(1));
    }

    private LocalDate dateForPeriodStart(YearMonth month, int periodStartDay) {
        return month.atDay(Math.min(periodStartDay, month.lengthOfMonth()));
    }

    private Integer requirePeriodStartDay(Integer periodStartDay) {
        if (periodStartDay == null || periodStartDay < 1 || periodStartDay > 31) {
            throw new IllegalArgumentException("Configura primero el día de inicio de tu corte con /perfil corte [día 1-31].");
        }

        return periodStartDay;
    }

    private ExpenseResponse entityToObject(Movement movement) {
        return new ExpenseResponse(
                movement.getMovementDate(),
                movement.getAmount(),
                movement.getDescription(),
                movement.getAccount().getAlias(),
                movement.getCategory() == null ? "Pendiente" : movement.getCategory().getName(),
                movement.getCategorizationStatus()
        );
    }

    public FinancialProfile findActiveProfile(Channel channel, String externalId) {
        System.out.println("[ExpensesService] finding active profile: channel="
                + channel
                + ", externalId=" + externalId);
        UserChannelIdentity identity = channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .orElseThrow(() -> new IllegalArgumentException("Primero debes iniciar con /start."));
        FinancialProfile profile = identity.getActiveProfile();
        if (profile == null) {
            throw new IllegalArgumentException("Primero debes iniciar con /start.");
        }

        System.out.println("[ExpensesService] active profile found: profileId=" + profile.getId());
        return profile;
    }

    public record ExpenseResponse(
            LocalDate movementDate,
            BigDecimal amount,
            String description,
            String accountAlias,
            String categoryName,
            CategorizationStatus categorizationStatus
    ) {
    }

    public record ExpenseListResponse(
            ExpensePeriod period,
            List<ExpenseResponse> expenses
    ) {
    }

    public record ExpensePeriod(
            LocalDate startDate,
            LocalDate endDate
    ) {
    }
}
