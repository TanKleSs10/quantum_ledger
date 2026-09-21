package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.service.command.ChatCommandFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class MessageRouterService {
    private static final Logger log = LoggerFactory.getLogger(MessageRouterService.class);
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
        log.debug("event=message_routing channel={} command={}", in.channel(), in.isCommand());

        String text = in.rawText() == null ? "" : in.rawText().trim();

        if (text.isBlank()) {
            log.debug("event=message_routing outcome=empty");
            return "Mensaje vacío.";
        }

        if (in.isCommand()) {
            log.debug("event=message_routing outcome=command");
            return commandFactory.resolve(text).execute(in);
        }

        if (movementImportInputService.looksLikeBatch(text)) {
            log.debug("event=message_routing outcome=movement_import");
            return movementImportInputService.handle(in);
        }

        log.debug("event=message_routing outcome=movement_input");
        return movementInputService.handle(in);
    }
}
