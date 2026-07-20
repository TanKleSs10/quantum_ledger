package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import org.springframework.stereotype.Component;

@Component
public class HelpCommand implements ChatCommand {

    @Override
    public String execute(IncomingMessageDTO incoming) {
        System.out.println("[HelpCommand] executing /ayuda for channel="
                + incoming.channel()
                + ", externalUserId=" + incoming.externalUserId());

        return """
                Claro, te ayudo a ubicarte.

                Por ahora puedes usar estos comandos:
                /start - Crea tu usuario o te saluda si ya existes.
                /ayuda - Muestra esta guía.
                /perfil - Ver y ajustar nombre, corte, presupuesto y ahorro.
                /cuenta - Administra tus cuentas.
                /gastos - Muestra tus últimos gastos.
                /resumen - Totales del corte.
                /categoria - Resuelve gastos pendientes de categoría.

                Para ver los subcomandos disponibles, usa:
                /perfil ayuda
                /cuenta ayuda
                /categoria ayuda

                Ejemplos:
                /gastos 20
                """;
    }
}
