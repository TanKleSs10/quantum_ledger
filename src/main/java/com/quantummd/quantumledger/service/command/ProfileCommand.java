package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;
import com.quantummd.quantumledger.service.event.InitialProfileSetupSubmittedEvent;
import com.quantummd.quantumledger.service.event.InternalEventBus;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class ProfileCommand implements ChatCommand {
    private final InternalEventBus eventBus;

    public ProfileCommand(InternalEventBus eventBus) {
        this.eventBus = eventBus;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        String text = incoming.rawText() == null ? "" : incoming.rawText().trim();
        String[] commandParts = text.split("\\s+", 3);

        if (commandParts.length < 2) {
            return "El comando /perfil ya está registrado. Falta conectar la consulta del perfil.";
        }

        String subcommand = commandParts[1].toLowerCase(Locale.ROOT);
        String raw = commandParts.length == 3 ? commandParts[2].trim() : "";

        return switch (subcommand) {
            case "config" -> configureInitialProfile(incoming, raw);
            case "nombre" -> "El subcomando /perfil nombre ya está registrado. Falta conectar la actualización del nombre.";
            case "corte" -> "El subcomando /perfil corte ya está registrado. Falta conectar la configuración del corte.";
            case "presupuesto" -> "El subcomando /perfil presupuesto ya está registrado. Falta conectar la configuración del presupuesto.";
            case "ahorro" -> "El subcomando /perfil ahorro ya está registrado. Falta conectar la configuración del ahorro.";
            case "ayuda" -> helpProfile();
            default -> "No reconozco ese subcomando. Usa /perfil ayuda para ver las opciones disponibles.";
        };
    }

    private String configureInitialProfile(IncomingMessageDTO incoming, String raw) {
        if (raw.isBlank()) {
            return """
                    Para configurar tu perfil inicial usa:
                    /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]

                    Ejemplo:
                    /perfil config Diego, 15, 12000, 3000
                    """;
        }

        return eventBus.publish(new InitialProfileSetupSubmittedEvent(
                incoming.channel(),
                incoming.externalUserId(),
                raw
        ));
    }

    private String helpProfile() {
        return """
                Claro, te ayudo con tu perfil. Puedes usar estos comandos:

                /perfil
                Ver nombre, corte, presupuesto y ahorro.

                /perfil config [nombre], [día de corte], [presupuesto mensual], [ahorro]
                Configura tu perfil inicial.

                /perfil nombre [nombre]
                Configura tu nombre.

                /perfil corte [día 1-31]
                Configura el día de inicio del corte.

                /perfil presupuesto [monto]
                Configura tu presupuesto mensual.

                /perfil ahorro [monto]
                Configura tu ahorro objetivo.

                /perfil ayuda
                Te vuelve a mostrar esta guía.
                """;
    }
}
