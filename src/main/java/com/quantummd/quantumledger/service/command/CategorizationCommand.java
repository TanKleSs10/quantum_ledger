package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class CategorizationCommand implements ChatCommand {
    @Override
    public String execute(IncomingMessageDTO incoming) {
        String text = incoming.rawText() == null ? "" : incoming.rawText().trim();
        String[] commandParts = text.split("\\s+", 3);
        System.out.println("[CategorizationCommand] executing /categoria: externalUserId="
                + incoming.externalUserId()
                + ", rawText='" + text + "'");

        if (commandParts.length < 2) {
            return help();
        }

        String subcommand = commandParts[1].toLowerCase(Locale.ROOT);

        return switch (subcommand) {
            case "aceptar", "elegir", "sugerir" -> "El flujo de categorización está registrado, pero falta conectar la lógica de pendientes.";
            case "ayuda" -> help();
            default -> "No reconozco ese subcomando. Usa /categoria ayuda para ver las opciones.";
        };
    }

    private String help() {
        return """
                Para resolver un gasto pendiente usa:

                /categoria aceptar
                Confirma la categoría sugerida.

                /categoria elegir [categoría]
                Asigna una categoría manualmente.

                /categoria sugerir [descripción más detallada]
                Pide otra sugerencia con más contexto.
                """;
    }
}
