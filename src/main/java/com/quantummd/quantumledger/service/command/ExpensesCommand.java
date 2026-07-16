package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;
import org.springframework.stereotype.Component;

@Component
public class ExpensesCommand implements ChatCommand {

    @Override
    public String execute(IncomingMessageDTO incoming) {
        System.out.println("[ExpensesCommand] executing /gastos for channel="
                + incoming.channel()
                + ", externalUserId=" + incoming.externalUserId());
        return "El comando /gastos ya está registrado. Falta conectar la lógica de movimientos recientes.";
    }
}
