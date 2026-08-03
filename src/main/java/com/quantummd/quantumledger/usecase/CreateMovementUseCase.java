package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryResolution;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateExpenseInput;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateMovementRequest;
import com.quantummd.quantumledger.dto.MovementDTOs.CreatePendingCategorizationRequest;
import com.quantummd.quantumledger.dto.MovementDTOs.MovementResult;
import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementPurpose;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.service.AccountService;
import com.quantummd.quantumledger.service.MovementService;
import com.quantummd.quantumledger.service.PendingCategorizationService;
import com.quantummd.quantumledger.utils.PublicCodeGenerator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class CreateMovementUseCase {
    private static final int PUBLIC_CODE_GENERATION_ATTEMPTS = 5;

    private final FinancialAccessGuard financialAccessGuard;
    private final AccountService accountService;
    private final MovementService movementService;
    private final PendingCategorizationService pendingCategorizationService;
    private final ResolveCategoryUseCase resolveCategoryUseCase;
    private final TransactionTemplate transactionTemplate;

    public CreateMovementUseCase(
            FinancialAccessGuard financialAccessGuard,
            AccountService accountService,
            MovementService movementService,
            PendingCategorizationService pendingCategorizationService,
            ResolveCategoryUseCase resolveCategoryUseCase,
            PlatformTransactionManager transactionManager
    ) {
        this.financialAccessGuard = financialAccessGuard;
        this.accountService = accountService;
        this.movementService = movementService;
        this.pendingCategorizationService = pendingCategorizationService;
        this.resolveCategoryUseCase = resolveCategoryUseCase;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public MovementResult createExpense(CreateExpenseInput input) {
        System.out.println("[CreateMovementUseCase] create expense started: channel="
                + input.channel()
                + ", externalId=" + input.externalId()
                + ", amount=" + input.amount()
                + ", accountAlias='" + input.accountAlias() + "'");
        AuthorizedFinancialContext context = financialAccessGuard.requireAuthorizedProfile(
                input.channel(),
                input.externalId()
        );
        UserChannelIdentity identity = context.identity();
        FinancialProfile profile = context.profile();
        Account account = accountService
                .findByAlias(profile, input.accountAlias())
                .orElseThrow(() -> new IllegalArgumentException("No encontré esa cuenta. Usa /cuenta lista para revisar tus cuentas."));
        CategoryResolution categoryResolution = resolveCategoryUseCase.resolve(
                profile,
                input.description(),
                input.amount(),
                account.getAlias()
        );
        String publicCode = generateAvailablePublicCode(profile);

        return transactionTemplate.execute(status -> persistExpense(
                input,
                identity,
                profile,
                account,
                categoryResolution,
                publicCode
        ));
    }

    private MovementResult persistExpense(
            CreateExpenseInput input,
            UserChannelIdentity identity,
            FinancialProfile profile,
            Account account,
            CategoryResolution categoryResolution,
            String publicCode
    ) {
        Movement movement = movementService.create(new CreateMovementRequest(
                profile,
                identity,
                publicCode,
                account,
                null,
                categoryResolution.resolved() ? categoryResolution.category() : null,
                categoryResolution.resolved() ? CategorizationStatus.CONFIRMED : CategorizationStatus.PENDING,
                MovementType.EXPENSE,
                input.amount(),
                input.description(),
                input.rawInput(),
                input.movementDate(),
                MovementPurpose.PERSONAL,
                false,
                input.channel()
        ));

        if (!categoryResolution.resolved()) {
            pendingCategorizationService.create(new CreatePendingCategorizationRequest(
                    identity,
                    movement,
                    categoryResolution.category(),
                    movement.getDescription(),
                    categoryResolution.keyword(),
                    categoryResolution.confidence()
            ));
        }

        return new MovementResult(
                movement,
                categoryResolution.category(),
                categoryResolution.keyword(),
                categoryResolution.confidence(),
                categoryResolution.message()
        );
    }

    private String generateAvailablePublicCode(FinancialProfile profile) {
        for (int attempt = 0; attempt < PUBLIC_CODE_GENERATION_ATTEMPTS; attempt++) {
            String publicCode = PublicCodeGenerator.generate();
            if (!movementService.existsByPublicCode(profile, publicCode)) {
                return publicCode;
            }
        }

        throw new IllegalStateException("No fue posible generar un código para el movimiento.");
    }
}
