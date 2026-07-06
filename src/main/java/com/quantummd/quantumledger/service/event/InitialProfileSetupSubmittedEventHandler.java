package com.quantummd.quantumledger.service.event;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.ProfileService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class InitialProfileSetupSubmittedEventHandler implements InternalEventHandler<InitialProfileSetupSubmittedEvent, String> {
    private final ProfileService profileService;

    public InitialProfileSetupSubmittedEventHandler(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Override
    public Class<InitialProfileSetupSubmittedEvent> eventType() {
        return InitialProfileSetupSubmittedEvent.class;
    }

    @Override
    public String handle(InitialProfileSetupSubmittedEvent event) {
        String[] parts = event.rawText().split(",", -1);

        if (parts.length != 4) {
            return """
                    Para terminar tu configuración inicial usa:
                    /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]

                    Ejemplo:
                    /perfil config Diego, 15, 12000, 3000
                    """;
        }

        try {
            profileService.configureInitialProfile(
                    Channel.valueOf(event.channel()),
                    event.externalUserId(),
                    parts[0],
                    Integer.valueOf(parts[1].trim()),
                    new BigDecimal(parts[2].trim()),
                    new BigDecimal(parts[3].trim())
            );
        } catch (NumberFormatException exception) {
            return "El corte, presupuesto y ahorro deben ser números. Ejemplo: /perfil config Diego, 15, 12000, 3000";
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }

        return "Listo, guardé tu configuración inicial. Usa /ayuda para ver qué puedes hacer.";
    }
}
