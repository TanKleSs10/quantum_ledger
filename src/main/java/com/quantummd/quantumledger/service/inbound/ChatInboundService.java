package com.quantummd.quantumledger.service.inbound;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.service.MessageRouterService;
import org.springframework.stereotype.Service;

@Service
public class ChatInboundService {
    private final MessageRouterService messageRouterService;

    public ChatInboundService(MessageRouterService messageRouterService) {
        this.messageRouterService = messageRouterService;
    }

    public String receive(IncomingMessageDTO in) {
        System.out.println("[ChatInboundService] inbound message received: channel="
                + in.channel()
                + ", externalUserId=" + in.externalUserId()
                + ", rawText='" + in.rawText() + "'"
                + ", isCommand=" + in.isCommand());

        return messageRouterService.route(in);
    }
}
