package com.quantummd.quantumledger.service.event;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.LoginResult;
import com.quantummd.quantumledger.service.LoginService;
import com.quantummd.quantumledger.service.ProfileService;
import org.springframework.stereotype.Component;

@Component
public class StartRequestedEventHandler implements InternalEventHandler<StartRequestedEvent, String> {
    private final LoginService loginService;
    private final ProfileService profileService;

    public StartRequestedEventHandler(LoginService loginService, ProfileService profileService) {
        this.loginService = loginService;
        this.profileService = profileService;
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
        Channel channel = Channel.valueOf(event.channel());
        LoginResult result = loginService.loginOrRegister(channel, event.externalUserId());

        if (result.isNewUser()) {
            System.out.println("[StartRequestedEventHandler] new user start response");
            return """
                ¡Bienvenido! Tu cuenta fue creada.

                Para terminar tu configuración inicial usa:
                /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]

                Ejemplo:
                /perfil config Diego, 15, 12000, 3000
                """;
        }

        if (profileService.hasPendingInitialSetup(channel, event.externalUserId())) {
            System.out.println("[StartRequestedEventHandler] pending profile setup response");
            return """
                Continuemos con tu configuración inicial.

                Usa:
                /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]

                Ejemplo:
                /perfil config Diego, 15, 12000, 3000
                """;
        }

        System.out.println("[StartRequestedEventHandler] returning existing user response");
        return "Bienvenido de vuelta.";
    }
}
