package com.quantummd.quantumledger.dto;

public record TelegramUpdateDTO(
        Long updateId,
        TelegramMessageDTO message
) {
}
