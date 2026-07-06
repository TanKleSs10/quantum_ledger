package com.quantummd.quantumledger.dto;

import java.util.List;

public record TelegramMessageDTO(
        Long messageId,
        TelegramChatDTO chat,
        String text,
        List<TelegramEntityDTO> entities
) {
}
