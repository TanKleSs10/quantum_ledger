package com.quantummd.quantumledger.service.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ChatCommandFactory {
    private static final Logger log = LoggerFactory.getLogger(ChatCommandFactory.class);
    private final Map<String, ChatCommand> commands;

    public ChatCommandFactory(
            StartCommand startCommand,
            HelpCommand helpCommand,
            AccountCommand accountCommand,
            ProfileCommand profileCommand,
            ExpensesCommand expensesCommand,
            SummaryCommand summaryCommand,
            CategorizationCommand categorizationCommand,
            ImportCommand importCommand,
            PendingCommand pendingCommand,
            PendingListCommand pendingListCommand,
            MovementCommand movementCommand
    ) {
        this.commands = Map.ofEntries(
                Map.entry("/start", startCommand),
                Map.entry("/ayuda", helpCommand),
                Map.entry("/perfil", profileCommand),
                Map.entry("/cuenta", accountCommand),
                Map.entry("/gastos", expensesCommand),
                Map.entry("/resumen", summaryCommand),
                Map.entry("/categoria", categorizationCommand),
                Map.entry("/importar", importCommand),
                Map.entry("/pendiente", pendingCommand),
                Map.entry("/pendientes", pendingListCommand),
                Map.entry("/movimiento", movementCommand)
        );
    }

    public ChatCommand resolve(String text) {
        String commandKey = text.trim().split("\\s+", 2)[0];
        log.debug("event=command_resolution outcome=started command={}", commandKey);

        ChatCommand command = commands.getOrDefault(commandKey, this::unknownCommand);
        log.debug("event=command_resolution outcome={} command={}",
                commands.containsKey(commandKey) ? "found" : "not_found", commandKey);
        return command;
    }

    private String unknownCommand(IncomingMessageDTO incoming) {
        log.debug("event=command_execution outcome=unknown_command");
        return "No reconozco ese comando. Usa /ayuda para ver las opciones disponibles.";
    }

}
