package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;
import org.springframework.stereotype.Component;

@Component
public class SummaryCommand implements ChatCommand {

    @Override
    public String execute(IncomingMessageDTO incoming) {
        return "El comando /resumen ya está registrado. Falta conectar la lógica del corte actual.";
    }
}
