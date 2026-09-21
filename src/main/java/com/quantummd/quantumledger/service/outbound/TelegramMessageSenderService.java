package com.quantummd.quantumledger.service.outbound;

import com.quantummd.quantumledger.entity.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TelegramMessageSenderService implements MessageSenderService {
    private static final Logger log = LoggerFactory.getLogger(TelegramMessageSenderService.class);

    private final RestClient restClient;
    private final String botToken;

    public TelegramMessageSenderService(@Value("${telegram.bot-token}") String botToken) {
        this.botToken = botToken == null ? "" : botToken.trim();
        this.restClient = RestClient.create("https://api.telegram.org");

        if (this.botToken.isBlank()) {
            throw new IllegalStateException("telegram.bot-token no está configurado.");
        }

        log.info("event=telegram_sender_initialized outcome=success");
    }

    @Override
    public void send(Channel channel, String externalUserId, String text) {
        if (channel != Channel.TELEGRAM) {
            log.warn("event=telegram_delivery outcome=unsupported_channel channel={}", channel);
            return;
        }

        log.debug("event=telegram_delivery outcome=started channel={}", channel);

        try {
            restClient.post()
                    .uri("/bot" + botToken + "/sendMessage")
                    .body(new SendMessageRequest(externalUserId, text))
                    .retrieve()
                    .toBodilessEntity();
            log.info("event=telegram_delivery outcome=success channel={}", channel);
        } catch (RuntimeException exception) {
            log.warn("event=telegram_delivery outcome=failure channel={} errorType={}",
                    channel,
                    exception.getClass().getSimpleName());
            throw exception;
        }
    }

    private record SendMessageRequest(String chat_id, String text) {
    }
}
