package com.quantummd.quantumledger.dto;

import java.util.List;

public final class TelegramDTOs {
    private TelegramDTOs() {
    }

    public record TelegramUpdateDTO(
            Long updateId,
            TelegramMessageDTO message
    ) {
    }

    public record TelegramMessageDTO(
            Long messageId,
            TelegramChatDTO chat,
            String text,
            List<TelegramEntityDTO> entities
    ) {
    }

    public record TelegramChatDTO(
            Long id,
            String type
    ) {
    }

    public record TelegramEntityDTO(
            Integer offset,
            Integer length,
            String type
    ) {
    }
}
