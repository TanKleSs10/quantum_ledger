package com.quantummd.quantumledger.service.event;

import com.quantummd.quantumledger.dto.AuthDTOs.LoginResult;
import com.quantummd.quantumledger.entity.AuthorizationStatus;
import com.quantummd.quantumledger.usecase.LoginOrRegisterUseCase;
import com.quantummd.quantumledger.usecase.ProfileUseCase;
import org.springframework.stereotype.Component;

@Component
public class StartRequestedEventHandler implements InternalEventHandler<StartRequestedEvent, String> {
    private final LoginOrRegisterUseCase loginOrRegisterUseCase;
    private final ProfileUseCase profileUseCase;

    public StartRequestedEventHandler(
            LoginOrRegisterUseCase loginOrRegisterUseCase,
            ProfileUseCase profileUseCase
    ) {
        this.loginOrRegisterUseCase = loginOrRegisterUseCase;
        this.profileUseCase = profileUseCase;
    }

    @Override
    public Class<StartRequestedEvent> eventType() {
        return StartRequestedEvent.class;
    }

    @Override
    public String handle(StartRequestedEvent event) {
        System.out.println("[StartRequestedEventHandler] handling start request: channel="
                + event.channel()
                + ", externalUserId=" + event.externalUserId());
        LoginResult result = loginOrRegisterUseCase.loginOrRegister(event.channel(), event.externalUserId());

        if (result.authorizationStatus() == AuthorizationStatus.PENDING) {
            System.out.println("[StartRequestedEventHandler] pending channel authorization response");
            return """
                    Este chat todavía no está autorizado para consultar información financiera.

                    Cuando vincules el canal desde tu cuenta podrás volver a usar /start.
                    """;
        }

        if (result.authorizationStatus() == AuthorizationStatus.REVOKED) {
            System.out.println("[StartRequestedEventHandler] revoked channel response");
            return """
                    El acceso de este chat fue revocado.

                    Por seguridad, vuelve a vincular el canal desde tu cuenta antes de continuar.
                    """;
        }

        if (result.isNewUser()) {
            System.out.println("[StartRequestedEventHandler] new user start response");
            return """
                ¡Bienvenido! Tu cuenta fue creada.

                Para terminar tu configuración inicial usa:
                /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]

                Ejemplo:
                /perfil config Diego, 15, 12000, 3000

                Ya incluí la cuenta Efectivo. Después agrega tus cuentas bancarias o tarjetas con:
                /cuenta nueva [alias], [tipo], [últimos 4 dígitos opcional]
                """;
        }

        if (profileUseCase.hasPendingInitialSetup(event.channel(), event.externalUserId())) {
            System.out.println("[StartRequestedEventHandler] pending profile setup response");
            return """
                Continuemos con tu configuración inicial.

                Usa:
                /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]

                Ejemplo:
                /perfil config Diego, 15, 12000, 3000

                Tu cuenta Efectivo ya está disponible. Cuando termines, agrega bancos o tarjetas con /cuenta nueva.
                """;
        }

        System.out.println("[StartRequestedEventHandler] returning existing user response");
        return """
                Bienvenido de vuelta.

                Revisa tus métodos de pago con /cuenta lista. La cuenta Efectivo viene incluida; agrega bancos o tarjetas con /cuenta nueva.
                """;
    }
}
