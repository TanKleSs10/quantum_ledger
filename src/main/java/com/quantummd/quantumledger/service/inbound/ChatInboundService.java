package com.quantummd.quantumledger.service.inbound;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.service.MessageRouterService;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.stereotype.Service;

@Service
public class ChatInboundService {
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

        System.out.println("[ChatInboundService] inbound message received: channel="
                + normalized.channel()
                + ", externalUserId=" + normalized.externalUserId()
                + ", rawText='" + normalized.rawText() + "'"
                + ", isCommand=" + normalized.isCommand());

        return messageRouterService.route(normalized);
    }
}
