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

                Antes de registrar movimientos, revisa tus métodos de pago con /cuenta lista.
                La cuenta Efectivo viene incluida. Agrega tus bancos o tarjetas con /cuenta nueva.

                Por ahora puedes usar estos comandos:
                /start - Crea tu usuario o te saluda si ya existes.
                /ayuda - Muestra esta guía.
                /perfil - Ver y ajustar nombre, corte, presupuesto y ahorro.
                /cuenta - Administra tus cuentas.
                /gastos - Muestra tus últimos gastos.
                /resumen - Totales del corte.
                /categoria - Resuelve gastos pendientes de categoría.
                /importar - Confirma una importación multilinea.
                /pendientes - Muestra capturas incompletas.
                /pendiente - Completa o cancela una captura.
                /movimiento - Corrige o anula un movimiento.

                Para ver los subcomandos disponibles, usa:
                /perfil ayuda
                /cuenta ayuda
                /categoria ayuda
                /categoria listar
                /importar ayuda
                /movimiento ayuda

                Ejemplos:
                /gastos 20
                """;
    }
}
