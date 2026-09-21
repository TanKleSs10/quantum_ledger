package com.quantummd.quantumledger.service.inbound;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.service.MessageRouterService;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ChatInboundService {
    private static final Logger log = LoggerFactory.getLogger(ChatInboundService.class);
    private final MessageRouterService messageRouterService;

    public ChatInboundService(MessageRouterService messageRouterService) {
        this.messageRouterService = messageRouterService;
    }

    public String receive(IncomingMessageDTO in) {
        IncomingMessageDTO normalized = new IncomingMessageDTO(
                in.channel(),
                in.externalUserId(),
                TextNormalizers.normalizeUnicodeSpaces(in.rawText()),
                in.isCommand()
        );

        log.debug("event=chat_message_received channel={} command={}",
                normalized.channel(),
                normalized.isCommand());

        return messageRouterService.route(normalized);
    }
}
