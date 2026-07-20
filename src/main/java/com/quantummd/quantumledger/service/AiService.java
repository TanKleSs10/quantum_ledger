package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.AiDTOs.AiRequest;
import com.quantummd.quantumledger.dto.AiDTOs.AiResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AiService {
    private static final String AI_ERROR_MESSAGE = "La IA no pudo procesar la solicitud en este momento.";

    private final ChatClient chatClient;

    public AiService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public <T> AiResult<T> generate(AiRequest request, Class<T> responseType) {
        try {
            System.out.println("[AiService] sending request: purpose=" + request.purpose());
            T response = chatClient.prompt()
                    .system(request.systemInstruction())
                    .user(request.userInput())
                    .call()
                    .entity(responseType, options -> options
                            .useProviderStructuredOutput()
                            .validateSchema());
            if (response == null) {
                System.out.println("[AiService] provider returned an empty response: purpose=" + request.purpose());
                return AiResult.error(AI_ERROR_MESSAGE);
            }

            System.out.println("[AiService] response received: purpose=" + request.purpose());
            return AiResult.success(response);
        } catch (RuntimeException exception) {
            System.out.println("[AiService] provider failed: purpose=" + request.purpose()
                    + ", errorType=" + exception.getClass().getSimpleName());
            return AiResult.error(AI_ERROR_MESSAGE);
        }
    }
}
