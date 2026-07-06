package com.quantummd.quantumledger.dto;

public record IncomingMessageDTO(
        String channel,
        String externalUserId,
        String rawText,
        boolean isCommand
) {
}
