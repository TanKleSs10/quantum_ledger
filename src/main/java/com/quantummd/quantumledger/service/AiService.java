package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.AiDTOs.AiRequest;
import com.quantummd.quantumledger.dto.AiDTOs.AiResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AiService {
    private static final String AI_ERROR_MESSAGE = "La IA no pudo procesar la solicitud en este momento.";
    private static final int MAX_DIAGNOSTIC_LENGTH = 800;

    private final ChatClient chatClient;
    private final String model;

    public AiService(
            ChatClient.Builder chatClientBuilder,
            @Value("${spring.ai.openai.chat.model:unknown}") String model
    ) {
        this.chatClient = chatClientBuilder.build();
        this.model = model;
        System.out.println("[AiService] initialized: provider=OpenAI, model=" + model);
    }

    public <T> AiResult<T> generate(AiRequest request, Class<T> responseType) {
        long startedAt = System.currentTimeMillis();
        try {
            System.out.println("[AiService] sending request: purpose=" + request.purpose()
                    + ", model=" + model
                    + ", responseType=" + responseType.getSimpleName());
            T response = chatClient.prompt()
                    .system(request.systemInstruction())
                    .user(request.userInput())
                    .call()
                    .entity(responseType, options -> options
                            .useProviderStructuredOutput()
                            .validateSchema());
            if (response == null) {
                System.out.println("[AiService] provider returned an empty response: purpose="
                        + request.purpose()
                        + ", model=" + model
                        + ", elapsedMs=" + elapsedMillis(startedAt));
                return AiResult.error(AI_ERROR_MESSAGE);
            }

            System.out.println("[AiService] response received: purpose=" + request.purpose()
                    + ", model=" + model
                    + ", elapsedMs=" + elapsedMillis(startedAt));
            return AiResult.success(response);
        } catch (RuntimeException exception) {
            System.out.println("[AiService] provider failed: purpose=" + request.purpose()
                    + ", model=" + model
                    + ", elapsedMs=" + elapsedMillis(startedAt)
                    + ", errorType=" + exception.getClass().getSimpleName()
                    + ", causes='" + diagnosticCauses(exception) + "'");
            return AiResult.error(AI_ERROR_MESSAGE);
        }
    }

    private long elapsedMillis(long startedAt) {
        return System.currentTimeMillis() - startedAt;
    }

    private String diagnosticCauses(Throwable exception) {
        StringBuilder diagnostic = new StringBuilder();
        Throwable current = exception;
        int depth = 0;

        while (current != null && depth < 5 && diagnostic.length() < MAX_DIAGNOSTIC_LENGTH) {
            if (!diagnostic.isEmpty()) {
                diagnostic.append(" -> ");
            }
            diagnostic.append(current.getClass().getSimpleName());

            String message = safeMessage(current.getMessage());
            if (!message.isBlank()) {
                diagnostic.append(": ").append(message);
            }

            current = current.getCause();
            depth++;
        }

        if (diagnostic.length() > MAX_DIAGNOSTIC_LENGTH) {
            return diagnostic.substring(0, MAX_DIAGNOSTIC_LENGTH) + "...";
        }
        return diagnostic.toString();
    }

    private String safeMessage(String message) {
        if (message == null) {
            return "";
        }

        return message
                .replaceAll("sk-[A-Za-z0-9_-]+", "[REDACTED]")
                .replaceAll("(?i)bearer\\s+\\S+", "Bearer [REDACTED]")
                .replace('\n', ' ')
                .replace('\r', ' ')
                .trim();
    }
}
