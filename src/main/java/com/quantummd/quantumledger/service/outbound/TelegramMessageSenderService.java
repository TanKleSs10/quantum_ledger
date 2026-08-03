package com.quantummd.quantumledger.service.outbound;

import com.quantummd.quantumledger.entity.Channel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TelegramMessageSenderService implements MessageSenderService {

    private final RestClient restClient;
    private final String botToken;

    public TelegramMessageSenderService(@Value("${telegram.bot-token}") String botToken) {
        this.botToken = botToken == null ? "" : botToken.trim();
        this.restClient = RestClient.create("https://api.telegram.org");

        if (this.botToken.isBlank()) {
            throw new IllegalStateException("telegram.bot-token no está configurado.");
        }

        System.out.println("[TelegramMessageSenderService] bot token configured.");
    }

    @Override
    public void send(Channel channel, String externalUserId, String text) {
        if (channel != Channel.TELEGRAM) {
            System.out.println("[TelegramMessageSenderService] skipping unsupported channel=" + channel);
            return;
        }

        System.out.println("[TelegramMessageSenderService] sending message.");

        try {
            restClient.post()
                    .uri("/bot" + botToken + "/sendMessage")
                    .body(new SendMessageRequest(externalUserId, text))
                    .retrieve()
                    .toBodilessEntity();
            System.out.println("[TelegramMessageSenderService] message sent");
        } catch (RuntimeException exception) {
            System.out.println("[TelegramMessageSenderService] message send failed: errorType="
                    + exception.getClass().getSimpleName());
            throw exception;
        }
    }

    private record SendMessageRequest(String chat_id, String text) {
    }
}
