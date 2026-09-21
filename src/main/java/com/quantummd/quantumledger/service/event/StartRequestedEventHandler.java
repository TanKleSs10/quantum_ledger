package com.quantummd.quantumledger.service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.AuthDTOs.LoginResult;
import com.quantummd.quantumledger.entity.AuthorizationStatus;
import com.quantummd.quantumledger.usecase.LoginOrRegisterUseCase;
import com.quantummd.quantumledger.usecase.ProfileUseCase;
import org.springframework.stereotype.Component;

@Component
public class StartRequestedEventHandler implements InternalEventHandler<StartRequestedEvent, String> {
    private static final Logger log = LoggerFactory.getLogger(StartRequestedEventHandler.class);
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
        log.debug("event=start_request outcome=started channel={}", event.channel());
        LoginResult result = loginOrRegisterUseCase.loginOrRegister(event.channel(), event.externalUserId());

        if (result.authorizationStatus() == AuthorizationStatus.PENDING) {
            log.info("event=start_request outcome=authorization_pending channel={}", event.channel());
            return """
                    Quantum Ledger se encuentra actualmente en una prueba piloto.

                    Este chat todavía no está autorizado. Cuando recibas acceso, vuelve a usar /start.
                    """;
        }

        if (result.authorizationStatus() == AuthorizationStatus.REVOKED) {
            log.warn("event=start_request outcome=authorization_revoked channel={}", event.channel());
            return """
                    El acceso de este chat fue revocado.

                    Por seguridad, vuelve a vincular el canal desde tu cuenta antes de continuar.
                    """;
        }

        if (result.isNewUser()) {
            log.info("event=start_request outcome=user_registered channel={}", event.channel());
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
            log.info("event=start_request outcome=profile_setup_pending channel={}", event.channel());
            return """
                Continuemos con tu configuración inicial.

                Usa:
                /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]

                Ejemplo:
                /perfil config Diego, 15, 12000, 3000

                Tu cuenta Efectivo ya está disponible. Cuando termines, agrega bancos o tarjetas con /cuenta nueva.
                """;
        }

        log.info("event=start_request outcome=existing_user channel={}", event.channel());
        return """
                Bienvenido de vuelta.

                Revisa tus métodos de pago con /cuenta lista. La cuenta Efectivo viene incluida; agrega bancos o tarjetas con /cuenta nueva.
                """;
    }
}
