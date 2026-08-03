package com.quantummd.quantumledger.service.event;

import com.quantummd.quantumledger.dto.AuthDTOs.LoginResult;
import com.quantummd.quantumledger.entity.AuthorizationStatus;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.entity.User;
import com.quantummd.quantumledger.usecase.LoginOrRegisterUseCase;
import com.quantummd.quantumledger.usecase.ProfileUseCase;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StartRequestedEventHandlerTest {
    private final LoginOrRegisterUseCase loginOrRegisterUseCase = mock(LoginOrRegisterUseCase.class);
    private final ProfileUseCase profileUseCase = mock(ProfileUseCase.class);
    private final StartRequestedEventHandler handler = new StartRequestedEventHandler(
            loginOrRegisterUseCase,
            profileUseCase
    );
    private final StartRequestedEvent event = new StartRequestedEvent(Channel.TELEGRAM, "123");

    @Test
    void welcomesNewAuthorizedUserAndRequestsProfileSetup() {
        when(loginOrRegisterUseCase.loginOrRegister(Channel.TELEGRAM, "123"))
                .thenReturn(result(true, AuthorizationStatus.AUTHORIZED));

        String response = handler.handle(event);

        assertThat(response)
                .contains("Tu cuenta fue creada")
                .contains("/perfil config")
                .contains("cuenta Efectivo")
                .contains("/cuenta nueva");
        verify(profileUseCase, never()).hasPendingInitialSetup(Channel.TELEGRAM, "123");
    }

    @Test
    void explainsPendingAuthorizationWithoutReadingFinancialProfile() {
        when(loginOrRegisterUseCase.loginOrRegister(Channel.TELEGRAM, "123"))
                .thenReturn(result(false, AuthorizationStatus.PENDING));

        String response = handler.handle(event);

        assertThat(response).contains("todavía no está autorizado");
        verify(profileUseCase, never()).hasPendingInitialSetup(Channel.TELEGRAM, "123");
    }

    @Test
    void explainsRevokedAuthorizationWithoutReadingFinancialProfile() {
        when(loginOrRegisterUseCase.loginOrRegister(Channel.TELEGRAM, "123"))
                .thenReturn(result(false, AuthorizationStatus.REVOKED));

        String response = handler.handle(event);

        assertThat(response).contains("acceso de este chat fue revocado");
        verify(profileUseCase, never()).hasPendingInitialSetup(Channel.TELEGRAM, "123");
    }

    @Test
    void continuesInitialSetupForExistingAuthorizedUser() {
        when(loginOrRegisterUseCase.loginOrRegister(Channel.TELEGRAM, "123"))
                .thenReturn(result(false, AuthorizationStatus.AUTHORIZED));
        when(profileUseCase.hasPendingInitialSetup(Channel.TELEGRAM, "123")).thenReturn(true);

        String response = handler.handle(event);

        assertThat(response)
                .contains("Continuemos con tu configuración inicial")
                .contains("/perfil config")
                .contains("Efectivo");
    }

    @Test
    void welcomesBackConfiguredAuthorizedUser() {
        when(loginOrRegisterUseCase.loginOrRegister(Channel.TELEGRAM, "123"))
                .thenReturn(result(false, AuthorizationStatus.AUTHORIZED));
        when(profileUseCase.hasPendingInitialSetup(Channel.TELEGRAM, "123")).thenReturn(false);

        assertThat(handler.handle(event))
                .contains("Bienvenido de vuelta")
                .contains("/cuenta lista")
                .contains("Efectivo");
    }

    private LoginResult result(boolean newUser, AuthorizationStatus authorizationStatus) {
        return new LoginResult(new User(), newUser, authorizationStatus);
    }
}
