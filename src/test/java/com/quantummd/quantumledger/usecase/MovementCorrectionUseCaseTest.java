package com.quantummd.quantumledger.usecase;

import com.quantummd.quantumledger.dto.AuthDTOs.AuthorizedFinancialContext;
import com.quantummd.quantumledger.entity.*;
import com.quantummd.quantumledger.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class MovementCorrectionUseCaseTest {
    private final FinancialAccessGuard guard = mock(FinancialAccessGuard.class);
    private final MovementService movementService = mock(MovementService.class);
    private final MovementRevisionService revisionService = mock(MovementRevisionService.class);
    private final PendingCategorizationService pendingService = mock(PendingCategorizationService.class);
    private final CategoryService categoryService = mock(CategoryService.class);
    private final FinancialProfile profile = new FinancialProfile();
    private final UserChannelIdentity identity = new UserChannelIdentity();
    private MovementCorrectionUseCase useCase;

    @BeforeEach
    void setUp() {
        identity.setChannel(Channel.TELEGRAM);
        when(guard.requireAuthorizedProfile(Channel.TELEGRAM, "123"))
                .thenReturn(new AuthorizedFinancialContext(identity, profile));
        useCase = new MovementCorrectionUseCase(guard, movementService, revisionService,
                mock(AccountService.class), categoryService,
                mock(ResolveCategoryUseCase.class), pendingService);
    }

    @Test
    void updatesAmountAfterRecordingPreviousVersion() {
        Movement movement = activeExpense();
        when(movementService.findByPublicCode(profile, "A1B2C")).thenReturn(movement);
        when(movementService.save(movement)).thenReturn(movement);

        useCase.update(Channel.TELEGRAM, "123", "A1B2C", "monto", "180");

        assertThat(movement.getAmount()).isEqualByComparingTo(new BigDecimal("180"));
        InOrder order = inOrder(revisionService, movementService);
        order.verify(revisionService).record(movement, identity, MovementRevisionType.UPDATE, "Corrección de monto");
        order.verify(movementService).save(movement);
    }

    @Test
    void voidsMovementAndCancelsOpenCategorization() {
        Movement movement = activeExpense();
        when(movementService.findByPublicCode(profile, "A1B2C")).thenReturn(movement);
        when(movementService.voidMovement(movement)).thenAnswer(invocation -> {
            movement.setStatus(MovementStatus.VOIDED);
            return movement;
        });

        useCase.voidMovement(Channel.TELEGRAM, "123", "A1B2C", "duplicado");

        assertThat(movement.getStatus()).isEqualTo(MovementStatus.VOIDED);
        verify(revisionService).record(movement, identity, MovementRevisionType.VOID, "duplicado");
        verify(pendingService).cancelOpen(movement);
    }

    @Test
    void movementLookupIsScopedToAuthorizedProfile() {
        when(movementService.findByPublicCode(profile, "OTHER"))
                .thenThrow(new IllegalArgumentException("No encontré un movimiento con el código OTHER."));

        assertThatThrownBy(() -> useCase.update(
                Channel.TELEGRAM, "123", "OTHER", "monto", "10"))
                .isInstanceOf(IllegalArgumentException.class);

        verify(movementService).findByPublicCode(profile, "OTHER");
        verifyNoInteractions(revisionService);
    }

    @Test
    void suggestsCorrectCategoryPathWhenParentIsWrong() {
        Movement movement = activeExpense();
        Category parent = new Category();
        parent.setName("Alimentación");
        Category category = new Category();
        category.setName("Botanas y antojos");
        category.setParent(parent);
        when(movementService.findByPublicCode(profile, "A1B2C")).thenReturn(movement);
        when(categoryService.findAvailableByName(
                profile,
                CategoryType.EXPENSE,
                "botanas y antojos"
        )).thenReturn(java.util.List.of(category));

        assertThatThrownBy(() -> useCase.update(
                Channel.TELEGRAM,
                "123",
                "A1B2C",
                "categoria",
                "Despensa > Botanas y antojos"
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Alimentación > Botanas y antojos")
                .hasMessageContaining("/movimiento A1B2C");
    }

    private Movement activeExpense() {
        Movement movement = new Movement();
        movement.setPublicCode("A1B2C"); movement.setStatus(MovementStatus.ACTIVE);
        movement.setMovementType(MovementType.EXPENSE); movement.setAmount(new BigDecimal("108"));
        movement.setDescription("cine"); movement.setMovementDate(LocalDate.of(2026, 8, 1));
        movement.setCategorizationStatus(CategorizationStatus.PENDING);
        return movement;
    }
}
