package com.quantummd.quantumledger.dto;

public final class AiDTOs {
    private AiDTOs() {
    }

    public record AiRequest(
            String purpose,
            String systemInstruction,
            String userInput
    ) {
    }

    public record AiResult<T>(
            T value,
            String message
    ) {
        public static <T> AiResult<T> success(T value) {
            return new AiResult<>(value, null);
        }

        public static <T> AiResult<T> error(String message) {
            return new AiResult<>(null, message);
        }

        public boolean successful() {
            return value != null;
        }
    }
}
