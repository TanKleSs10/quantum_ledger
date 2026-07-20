package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.CategoryDTOs.CategoryResolution;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateExpenseInput;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateMovementRequest;
import com.quantummd.quantumledger.dto.MovementDTOs.CreatePendingCategorizationRequest;
import com.quantummd.quantumledger.dto.MovementDTOs.MovementResult;
import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementPurpose;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.repository.UserChannelIdentityRepository;
import com.quantummd.quantumledger.service.AccountService;
import com.quantummd.quantumledger.service.MovementService;
import com.quantummd.quantumledger.service.PendingCategorizationService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CreateMovementUseCase {
    private final UserChannelIdentityRepository channelIdentityRepository;
    private final AccountService accountService;
    private final MovementService movementService;
    private final PendingCategorizationService pendingCategorizationService;
    private final ResolveCategoryUseCase resolveCategoryUseCase;

    public CreateMovementUseCase(
            UserChannelIdentityRepository channelIdentityRepository,
            AccountService accountService,
            MovementService movementService,
            PendingCategorizationService pendingCategorizationService,
            ResolveCategoryUseCase resolveCategoryUseCase
    ) {
        this.channelIdentityRepository = channelIdentityRepository;
        this.accountService = accountService;
        this.movementService = movementService;
        this.pendingCategorizationService = pendingCategorizationService;
        this.resolveCategoryUseCase = resolveCategoryUseCase;
    }

    @Transactional
    public MovementResult createExpense(CreateExpenseInput input) {
        System.out.println("[CreateMovementUseCase] create expense started: channel="
                + input.channel()
                + ", externalId=" + input.externalId()
                + ", amount=" + input.amount()
                + ", accountAlias='" + input.accountAlias() + "'");
        UserChannelIdentity identity = findIdentity(input.channel(), input.externalId());
        FinancialProfile profile = activeProfile(identity);
        Account account = accountService
                .findByAlias(profile, input.accountAlias())
                .orElseThrow(() -> new IllegalArgumentException("No encontré esa cuenta. Usa /cuenta lista para revisar tus cuentas."));
        CategoryResolution categoryResolution = resolveCategoryUseCase.resolve(
                profile,
                input.description(),
                input.amount(),
                account.getAlias()
        );

        Movement movement = movementService.create(new CreateMovementRequest(
                profile,
                account,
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

    private UserChannelIdentity findIdentity(Channel channel, String externalId) {
        return channelIdentityRepository.findByChannelAndExternalId(channel, externalId)
                .orElseThrow(() -> new IllegalArgumentException("Primero debes iniciar con /start."));
    }

    private FinancialProfile activeProfile(UserChannelIdentity identity) {
        FinancialProfile profile = identity.getActiveProfile();
        if (profile == null) {
            throw new IllegalArgumentException("Primero debes iniciar con /start.");
        }

        return profile;
    }
}
