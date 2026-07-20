package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ChatCommandFactory {
    private final Map<String, ChatCommand> commands;

    public ChatCommandFactory(
            StartCommand startCommand,
            HelpCommand helpCommand,
            AccountCommand accountCommand,
            ProfileCommand profileCommand,
            ExpensesCommand expensesCommand,
            SummaryCommand summaryCommand,
            CategorizationCommand categorizationCommand
    ) {
        this.commands = Map.of(
                "/start", startCommand,
                "/ayuda", helpCommand,
                "/perfil", profileCommand,
                "/cuenta", accountCommand,
                "/gastos", expensesCommand,
                "/resumen", summaryCommand,
                "/categoria", categorizationCommand
        );
    }

    public ChatCommand resolve(String text) {
        String commandKey = text.split(" ")[0]; // toma solo "/start", ignora argumentos después
        System.out.println("[ChatCommandFactory] resolving commandKey='" + commandKey + "'");

        ChatCommand command = commands.getOrDefault(commandKey, this::unknownCommand);
        System.out.println("[ChatCommandFactory] command found=" + commands.containsKey(commandKey));
        return command;
    }

    private String unknownCommand(IncomingMessageDTO incoming) {
        System.out.println("[ChatCommandFactory] unknown command received. rawText='" + incoming.rawText() + "'");
        return "No reconozco ese comando. Usa /ayuda para ver las opciones disponibles.";
    }

}
