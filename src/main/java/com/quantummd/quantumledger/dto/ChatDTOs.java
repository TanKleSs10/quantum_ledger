package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.Channel;

public final class ChatDTOs {
    private ChatDTOs() {
    }

    public record IncomingMessageDTO(
            Channel channel,
            String externalUserId,
            String rawText,
            boolean isCommand
    ) {
    }
}
