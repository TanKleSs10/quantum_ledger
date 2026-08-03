package com.quantummd.quantumledger.service.inbound;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.MessageRouterService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatInboundServiceTest {

    private final MessageRouterService messageRouterService = mock(MessageRouterService.class);
    private final ChatInboundService chatInboundService = new ChatInboundService(messageRouterService);

    @Test
    void receiveDelegatesIncomingMessageToRouter() {
        IncomingMessageDTO in = new IncomingMessageDTO(Channel.TELEGRAM, "123", "/start", true);

        when(messageRouterService.route(in)).thenReturn("Bienvenido de vuelta.");

        String response = chatInboundService.receive(in);

        assertThat(response).isEqualTo("Bienvenido de vuelta.");
        verify(messageRouterService).route(in);
    }

    @Test
    void receiveNormalizesUnicodeSpacesBeforeRouting() {
        IncomingMessageDTO in = new IncomingMessageDTO(
                Channel.TELEGRAM,
                "123",
                "/cuenta\u00A0nueva Nu, debito, 1234",
                true
        );
        IncomingMessageDTO normalized = new IncomingMessageDTO(
                Channel.TELEGRAM,
                "123",
                "/cuenta nueva Nu, debito, 1234",
                true
        );
        when(messageRouterService.route(normalized)).thenReturn("Cuenta creada: Nu");

        String response = chatInboundService.receive(in);

        assertThat(response).isEqualTo("Cuenta creada: Nu");
        verify(messageRouterService).route(normalized);
    }
}
