package com.quantummd.quantumledger.controller;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramUpdateDTO;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.InboundEventService;
import com.quantummd.quantumledger.service.inbound.ChatInboundService;
import com.quantummd.quantumledger.service.observability.OperationalMetrics;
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
    private final InboundEventService inboundEventService;
    private final OperationalMetrics metrics;
    private final String webhookSecret;

    public Webhook(
            ChatInboundService chatInboundService,
            MessageSenderService messageSenderService,
            InboundEventService inboundEventService,
            OperationalMetrics metrics,
            @Value("${telegram.webhook-secret:}") String webhookSecret
    ) {
        this.chatInboundService = chatInboundService;
        this.messageSenderService = messageSenderService;
        this.inboundEventService = inboundEventService;
        this.metrics = metrics;
        this.webhookSecret = webhookSecret == null ? "" : webhookSecret.trim();
    }

    @PostMapping("/telegram")
    public ResponseEntity<String> receive(
            @RequestHeader(value = TELEGRAM_SECRET_HEADER, required = false) String requestSecret,
            @RequestBody TelegramUpdateDTO update
    ) {
        if (!hasValidSecret(requestSecret)) {
            metrics.inboundRejected();
            log.warn("Rejected Telegram webhook request with invalid secret");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("unauthorized");
        }

        String externalEventId;
        try {
            externalEventId = externalEventId(update);
        } catch (IllegalArgumentException exception) {
            log.warn("Rejected Telegram webhook request without an event identifier");
            return ResponseEntity.badRequest().body("invalid update");
        }

        if (!inboundEventService.claim(Channel.TELEGRAM, externalEventId)) {
            metrics.inboundDuplicate();
            log.info("Ignoring duplicate Telegram update");
            return ResponseEntity.ok("ok");
        }

        if (!isSupportedMessage(update)) {
            inboundEventService.markCompleted(Channel.TELEGRAM, externalEventId);
            metrics.inboundUnsupported();
            log.info("Ignoring unsupported Telegram update type");
            return ResponseEntity.ok("ok");
        }

        try {
            log.info("Telegram update received");
            IncomingMessageDTO in = toIncomingMessage(update);
            log.debug("Telegram message mapped: channel={}, command={}", in.channel(), in.isCommand());
            String res = chatInboundService.receive(in);
            inboundEventService.markCompleted(Channel.TELEGRAM, externalEventId);

            try {
                messageSenderService.send(in.channel(), in.externalUserId(), res);
            } catch (RuntimeException exception) {
                log.error("Financial operation completed but Telegram response failed: errorType={}",
                        exception.getClass().getSimpleName());
            }

            log.info("Telegram update processed successfully");
            metrics.inboundCompleted();
            return ResponseEntity.ok("ok");
        } catch (Exception exception) {
            inboundEventService.markFailed(Channel.TELEGRAM, externalEventId);
            metrics.inboundFailed();
            log.error("Failed to process Telegram update: errorType={}", exception.getClass().getSimpleName());
            return ResponseEntity.internalServerError().body("fail");
        }
    }

    private String externalEventId(TelegramUpdateDTO update) {
        if (update != null && update.updateId() != null) {
            return "update:" + update.updateId();
        }
        if (update != null && update.message() != null
                && update.message().messageId() != null
                && update.message().chat() != null
                && update.message().chat().id() != null) {
            return "message:" + update.message().chat().id() + ":" + update.message().messageId();
        }
        throw new IllegalArgumentException("Telegram update without identifier");
    }

    private boolean isSupportedMessage(TelegramUpdateDTO update) {
        return update.message() != null
                && update.message().chat() != null
                && update.message().chat().id() != null
                && update.message().text() != null;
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
