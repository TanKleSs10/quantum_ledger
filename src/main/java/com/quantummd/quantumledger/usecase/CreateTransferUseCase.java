package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateMovementRequest;
import com.quantummd.quantumledger.dto.MovementDTOs.CreateTransferInput;
import com.quantummd.quantumledger.entity.Account;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementPurpose;
import com.quantummd.quantumledger.entity.MovementType;
import com.quantummd.quantumledger.service.AccountService;
import com.quantummd.quantumledger.service.MovementService;
import com.quantummd.quantumledger.utils.PublicCodeGenerator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CreateTransferUseCase {
    private static final int PUBLIC_CODE_GENERATION_ATTEMPTS = 5;

    private final FinancialAccessGuard financialAccessGuard;
    private final AccountService accountService;
    private final MovementService movementService;

    public CreateTransferUseCase(
            FinancialAccessGuard financialAccessGuard,
            AccountService accountService,
            MovementService movementService
    ) {
        this.financialAccessGuard = financialAccessGuard;
        this.accountService = accountService;
        this.movementService = movementService;
    }

    @Transactional
    public Movement createTransfer(CreateTransferInput input) {
        AuthorizedFinancialContext context = financialAccessGuard.requireAuthorizedProfile(
                input.channel(),
                input.externalId()
        );
        FinancialProfile profile = context.profile();
        Account sourceAccount = findAccount(profile, input.sourceAccountAlias());
        Account destinationAccount = findAccount(profile, input.destinationAccountAlias());

        if (sourceAccount.getId().equals(destinationAccount.getId())) {
            throw new IllegalArgumentException("La cuenta origen y la cuenta destino deben ser diferentes.");
        }

        return movementService.create(new CreateMovementRequest(
                profile,
                context.identity(),
                generateAvailablePublicCode(profile),
                sourceAccount,
                destinationAccount,
                null,
                CategorizationStatus.NOT_APPLICABLE,
                MovementType.TRANSFER,
                input.amount(),
                input.description(),
                input.rawInput(),
                input.movementDate(),
                MovementPurpose.PERSONAL,
                false,
                input.channel()
        ));
    }

    private Account findAccount(FinancialProfile profile, String alias) {
        return accountService.findByAlias(profile, alias)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No encontré la cuenta " + alias + ". Usa /cuenta lista para revisar tus cuentas."
                ));
    }

    private String generateAvailablePublicCode(FinancialProfile profile) {
        for (int attempt = 0; attempt < PUBLIC_CODE_GENERATION_ATTEMPTS; attempt++) {
            String publicCode = PublicCodeGenerator.generate();
            if (!movementService.existsByPublicCode(profile, publicCode)) {
                return publicCode;
            }
        }

        throw new IllegalStateException("No fue posible generar un código para la transferencia.");
    }
}
