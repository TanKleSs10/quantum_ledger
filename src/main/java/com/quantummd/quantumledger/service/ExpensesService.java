package com.quantummd.quantumledger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseListResponse;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpensePeriod;
import com.quantummd.quantumledger.dto.ExpenseDTOs.ExpenseResponse;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementStatus;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.repository.MovementRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class ExpensesService {
    private static final Logger log = LoggerFactory.getLogger(ExpensesService.class);
    private final MovementRepository movementRepository;

    public ExpensesService(MovementRepository movementRepository) {
        this.movementRepository = movementRepository;
    }

    @Transactional(readOnly = true)
    public ExpenseListResponse listExpensesByPeriod(
            FinancialProfile profile,
            ExpensePeriod period,
            Integer limit
    ) {
        Pageable pageable = limit == null ? Pageable.unpaged() : PageRequest.of(0, limit);
        log.debug("event=expense_query outcome=started profileId={} startDate={} endDate={} paged={}",
                profile.getId(), period.startDate(), period.endDate(), pageable.isPaged());

        List<ExpenseResponse> expenses = movementRepository.findByFinancialProfileAndMovementTypeAndStatusAndMovementDateBetweenOrderByMovementDateDescCreatedAtDesc(
                        profile,
                        MovementType.EXPENSE,
                        MovementStatus.ACTIVE,
                        period.startDate(),
                        period.endDate(),
                        pageable
                )
                .stream()
                .map(this::entityToObject)
                .toList();

        log.debug("event=expense_query outcome=success profileId={} count={}",
                profile.getId(), expenses.size());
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
                movement.getPublicCode(),
                movement.getMovementDate(),
                movement.getAmount(),
                movement.getDescription(),
                movement.getSourceAccount().getAlias(),
                movement.getCategory() == null ? "Pendiente" : movement.getCategory().getName(),
                movement.getCategorizationStatus()
        );
    }
}
