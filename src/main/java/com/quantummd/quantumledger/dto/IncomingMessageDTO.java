package com.quantummd.quantumledger.dto;

import com.quantummd.quantumledger.entity.Channel;

public record IncomingMessageDTO(
        Channel channel,
        String externalUserId,
        String rawText,
        boolean isCommand
) {
}
