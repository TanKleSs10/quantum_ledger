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
                Claro que puedo ayudarte.

                Si quieres agregar un movimiento, mándamelo así:
                [fecha], monto, descripción, [alias de cuenta]

                La fecha es opcional. Si no la escribes, lo registro con la fecha de hoy.
                Usa formato YYYY-MM-DD cuando quieras indicar una fecha específica.

                Para el monto, escribe un número normal para gasto o agrega + si es ingreso.
                La descripción puede ser cualquier texto breve que te ayude a reconocerlo.
                El alias de cuenta también es opcional.

                Ejemplos:
                80, despensa, efectivo
                2026-07-04, 80, despensa, efectivo
                +1500, pago freelance, nómina

                También tienes disponibles estos comandos:
                /start - Crea tu usuario o te saluda si ya existes.
                /ayuda - Muestra esta guía.
                /perfil - Ver nombre, corte, presupuesto y ahorro.
                /cuenta - Administra tus cuentas.
                /gastos - Detalle de movimientos recientes.
                /resumen - Totales del corte: gastado, disponible vs presupuesto, por categoría.

                Para ver los subcomandos de cada sección, usa:
                /perfil ayuda
                /cuenta ayuda
                """;
    }
}
