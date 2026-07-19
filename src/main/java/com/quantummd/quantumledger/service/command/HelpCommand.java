package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;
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

                Para ver los subcomandos disponibles, usa:
                /perfil ayuda
                /cuenta ayuda

                Puedes pedir más movimientos con:
                /gastos 20

                Próximamente:
                /resumen - Totales del corte.
                """;
    }
}
