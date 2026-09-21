package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.dto.AiDTOs.AiRequest;
import com.quantummd.quantumledger.dto.AiDTOs.AiResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AiService {
    private static final Logger log = LoggerFactory.getLogger(AiService.class);
    private static final String AI_ERROR_MESSAGE = "La IA no pudo procesar la solicitud en este momento.";

    private final ChatClient chatClient;
    private final String model;

    public AiService(
            ChatClient.Builder chatClientBuilder,
            @Value("${spring.ai.openai.chat.model:unknown}") String model
    ) {
        this.chatClient = chatClientBuilder.build();
        this.model = model;
        log.info("event=ai_client_initialized outcome=success provider=OpenAI model={}", model);
    }

    public <T> AiResult<T> generate(AiRequest request, Class<T> responseType) {
        long startedAt = System.currentTimeMillis();
        try {
            log.debug("event=ai_request outcome=started purpose={} model={} responseType={}",
                    request.purpose(),
                    model,
                    responseType.getSimpleName());
            T response = chatClient.prompt()
                    .system(request.systemInstruction())
                    .user(request.userInput())
                    .call()
                    .entity(responseType, options -> options
                            .useProviderStructuredOutput()
                            .validateSchema());
            if (response == null) {
                log.warn("event=ai_request outcome=empty_response purpose={} model={} durationMs={}",
                        request.purpose(),
                        model,
                        elapsedMillis(startedAt));
                return AiResult.error(AI_ERROR_MESSAGE);
            }

            log.info("event=ai_request outcome=success purpose={} model={} durationMs={}",
                    request.purpose(),
                    model,
                    elapsedMillis(startedAt));
            return AiResult.success(response);
        } catch (RuntimeException exception) {
            log.warn("event=ai_request outcome=failure purpose={} model={} durationMs={} errorType={}",
                    request.purpose(),
                    model,
                    elapsedMillis(startedAt),
                    exception.getClass().getSimpleName());
            return AiResult.error(AI_ERROR_MESSAGE);
        }
    }

    private long elapsedMillis(long startedAt) {
        return System.currentTimeMillis() - startedAt;
    }

}
