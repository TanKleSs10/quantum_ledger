package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.dto.ImportDTOs.ImportConfirmationResult;
import com.quantummd.quantumledger.entity.CategorizationStatus;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.FinancialProfile;
import com.quantummd.quantumledger.entity.Movement;
import com.quantummd.quantumledger.entity.MovementImportBatch;
import com.quantummd.quantumledger.entity.MovementImportBatchStatus;
import com.quantummd.quantumledger.entity.MovementImportLine;
import com.quantummd.quantumledger.entity.MovementImportLineStatus;
import com.quantummd.quantumledger.entity.UserChannelIdentity;
import com.quantummd.quantumledger.service.AccountService;
import com.quantummd.quantumledger.service.MovementImportService;
import com.quantummd.quantumledger.service.MovementInputParser;
import com.quantummd.quantumledger.service.MovementService;
import com.quantummd.quantumledger.service.PendingCategorizationService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MovementImportUseCaseTest {

    @Test
    void repeatedConfirmationReturnsExistingResultWithoutCreatingMovements() {
        FinancialAccessGuard accessGuard = mock(FinancialAccessGuard.class);
        MovementImportService importService = mock(MovementImportService.class);
        MovementService movementService = mock(MovementService.class);
        FinancialProfile profile = new FinancialProfile();
        UserChannelIdentity identity = new UserChannelIdentity();
        identity.setChannel(Channel.TELEGRAM);
        when(accessGuard.requireAuthorizedProfile(Channel.TELEGRAM, "123"))
                .thenReturn(new AuthorizedFinancialContext(identity, profile));

        MovementImportBatch batch = new MovementImportBatch();
        batch.setPublicCode("A1B2C");
        batch.setStatus(MovementImportBatchStatus.COMPLETED);
        batch.setInvalidLines(1);
        when(importService.findForUpdate(profile, "A1B2C")).thenReturn(batch);

        Movement movement = new Movement();
        movement.setCategorizationStatus(CategorizationStatus.PENDING);
        MovementImportLine line = new MovementImportLine();
        line.setStatus(MovementImportLineStatus.IMPORTED);
        line.setMovement(movement);
        when(importService.listLines(batch)).thenReturn(List.of(line));

        MovementImportUseCase useCase = new MovementImportUseCase(
                accessGuard,
                new MovementInputParser(),
                mock(AccountService.class),
                importService,
                movementService,
                mock(PendingCategorizationService.class),
                mock(ResolveCategoryUseCase.class)
        );

        ImportConfirmationResult result = useCase.confirm(Channel.TELEGRAM, "123", "a1b2c");

        assertThat(result.alreadyConfirmed()).isTrue();
        assertThat(result.importedLines()).isEqualTo(1);
        assertThat(result.pendingCategories()).isEqualTo(1);
        assertThat(result.invalidLines()).isEqualTo(1);
        verify(movementService, never()).create(org.mockito.ArgumentMatchers.any());
    }
}
