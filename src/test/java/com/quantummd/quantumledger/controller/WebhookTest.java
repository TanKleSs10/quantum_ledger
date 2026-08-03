package com.quantummd.quantumledger.controller;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramChatDTO;
import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramEntityDTO;
import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramMessageDTO;
import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramUpdateDTO;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.InboundEventService;
import com.quantummd.quantumledger.service.inbound.ChatInboundService;
import com.quantummd.quantumledger.service.observability.OperationalMetrics;
import com.quantummd.quantumledger.service.outbound.MessageSenderService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WebhookTest {
    private final ChatInboundService chatInboundService = mock(ChatInboundService.class);
    private final MessageSenderService messageSenderService = mock(MessageSenderService.class);
    private final InboundEventService inboundEventService = mock(InboundEventService.class);
    private final OperationalMetrics metrics = mock(OperationalMetrics.class);
    private final Webhook webhook = new Webhook(
            chatInboundService,
            messageSenderService,
            inboundEventService,
            metrics,
            "expected-secret"
    );

    @Test
    void rejectsRequestWithoutValidSecretBeforeProcessingUpdate() {
        var response = webhook.receive(null, commandUpdate());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(chatInboundService, never()).receive(any());
        verify(messageSenderService, never()).send(any(), any(), any());
        verify(inboundEventService, never()).claim(any(), any());
    }

    @Test
    void processesRequestWithValidSecret() {
        when(inboundEventService.claim(Channel.TELEGRAM, "update:123")).thenReturn(true);
        when(chatInboundService.receive(any(IncomingMessageDTO.class))).thenReturn("respuesta");

        var response = webhook.receive("expected-secret", commandUpdate());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("ok");
        verify(chatInboundService).receive(any(IncomingMessageDTO.class));
        verify(messageSenderService).send(any(), any(), any());
        verify(inboundEventService).markCompleted(Channel.TELEGRAM, "update:123");
    }

    @Test
    void ignoresAlreadyClaimedUpdate() {
        when(inboundEventService.claim(Channel.TELEGRAM, "update:123")).thenReturn(false);

        var response = webhook.receive("expected-secret", commandUpdate());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(chatInboundService, never()).receive(any());
        verify(messageSenderService, never()).send(any(), any(), any());
    }

    @Test
    void ignoresUnsupportedUpdateAfterClaimingIt() {
        TelegramUpdateDTO update = new TelegramUpdateDTO(321L, null);
        when(inboundEventService.claim(Channel.TELEGRAM, "update:321")).thenReturn(true);

        var response = webhook.receive("expected-secret", update);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(inboundEventService).markCompleted(Channel.TELEGRAM, "update:321");
        verify(chatInboundService, never()).receive(any());
    }

    private TelegramUpdateDTO commandUpdate() {
        return new TelegramUpdateDTO(
                123L,
                new TelegramMessageDTO(
                        456L,
                        new TelegramChatDTO(789L, "private"),
                        "/start",
                        List.of(new TelegramEntityDTO(0, 6, "bot_command"))
                )
        );
    }
}
