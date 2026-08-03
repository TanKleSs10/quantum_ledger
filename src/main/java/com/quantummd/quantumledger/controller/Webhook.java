package com.quantummd.quantumledger.controller;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramUpdateDTO;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.inbound.ChatInboundService;
import com.quantummd.quantumledger.service.outbound.MessageSenderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/webhook")
public class Webhook {
    private static final Logger log = LoggerFactory.getLogger(Webhook.class);
    private static final String TELEGRAM_SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

    private final ChatInboundService chatInboundService;
    private final MessageSenderService messageSenderService;
    private final String webhookSecret;

    public Webhook(
            ChatInboundService chatInboundService,
            MessageSenderService messageSenderService,
            @Value("${telegram.webhook-secret:}") String webhookSecret
    ) {
        this.chatInboundService = chatInboundService;
        this.messageSenderService = messageSenderService;
        this.webhookSecret = webhookSecret == null ? "" : webhookSecret.trim();
    }

    @PostMapping("/telegram")
    public ResponseEntity<String> receive(
            @RequestHeader(value = TELEGRAM_SECRET_HEADER, required = false) String requestSecret,
            @RequestBody TelegramUpdateDTO update
    ) {
        if (!hasValidSecret(requestSecret)) {
            log.warn("Rejected Telegram webhook request with invalid secret");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("unauthorized");
        }

        IncomingMessageDTO in = null;

        try {
            log.info("Telegram update received");
            in = toIncomingMessage(update);
            log.debug("Telegram message mapped: channel={}, command={}", in.channel(), in.isCommand());
            String res = chatInboundService.receive(in);
            messageSenderService.send(in.channel(), in.externalUserId(), res);
            log.info("Telegram update processed successfully");
            return ResponseEntity.ok("ok");
        } catch (Exception exception) {
            if (in != null) {
                messageSenderService.send(
                        in.channel(),
                        in.externalUserId(),
                        "Ocurrió un error al procesar tu mensaje. Intenta de nuevo."
                );
            }
            log.error("Failed to process Telegram update: errorType={}", exception.getClass().getSimpleName());
            return ResponseEntity.internalServerError().body("fail");
        }
    }

    private boolean hasValidSecret(String requestSecret) {
        if (webhookSecret.isBlank() || requestSecret == null) {
            return false;
        }

        return MessageDigest.isEqual(
                webhookSecret.getBytes(StandardCharsets.UTF_8),
                requestSecret.getBytes(StandardCharsets.UTF_8)
        );
    }

    private IncomingMessageDTO toIncomingMessage(TelegramUpdateDTO update) {
        boolean isCommand = update.message().entities() != null
                && update.message().entities().stream()
                .anyMatch(e -> "bot_command".equals(e.type()));

        return new IncomingMessageDTO(
                Channel.TELEGRAM,
                String.valueOf(update.message().chat().id()),
                update.message().text(),
                isCommand
        );
    }
}
