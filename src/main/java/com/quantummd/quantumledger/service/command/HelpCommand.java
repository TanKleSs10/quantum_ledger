package com.quantummd.quantumledger.service.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import org.springframework.stereotype.Component;

@Component
public class HelpCommand implements ChatCommand {
    private static final Logger log = LoggerFactory.getLogger(HelpCommand.class);

    @Override
    public String execute(IncomingMessageDTO incoming) {
        log.debug("event=command_execution outcome=started command=/ayuda channel={}", incoming.channel());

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
