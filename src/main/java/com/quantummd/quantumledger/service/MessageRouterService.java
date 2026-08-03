package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.service.command.ChatCommandFactory;
import org.springframework.stereotype.Service;

@Service
public class MessageRouterService {
    private final ChatCommandFactory commandFactory;
    private final MovementInputService movementInputService;
    private final MovementImportInputService movementImportInputService;

    public MessageRouterService(
            ChatCommandFactory commandFactory,
            MovementInputService movementInputService,
            MovementImportInputService movementImportInputService
    ) {
        this.commandFactory = commandFactory;
        this.movementInputService = movementInputService;
        this.movementImportInputService = movementImportInputService;
    }

    public String route(IncomingMessageDTO in) {
        System.out.println("[MessageRouterService] route input: channel="
                + in.channel()
                + ", externalUserId=" + in.externalUserId()
                + ", rawText='" + in.rawText() + "'"
                + ", isCommand=" + in.isCommand());

        String text = in.rawText() == null ? "" : in.rawText().trim();

        if (text.isBlank()) {
            System.out.println("[MessageRouterService] empty text received. Returning fallback response.");
            return "Mensaje vacío.";
        }

        if (in.isCommand()) {
            System.out.println("[MessageRouterService] command detected. Resolving command for text='" + text + "'");
            String response = commandFactory.resolve(text).execute(in);
            System.out.println("[MessageRouterService] command response='" + response + "'");
            return response;
        }

        if (movementImportInputService.looksLikeBatch(text)) {
            System.out.println("[MessageRouterService] multiline movement block detected.");
            return movementImportInputService.handle(in);
        }

        System.out.println("[MessageRouterService] plain text received. Delegating to movement input.");
        return movementInputService.handle(in);
    }
}
