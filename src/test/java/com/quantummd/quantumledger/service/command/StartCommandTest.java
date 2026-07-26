package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.event.InternalEventBus;
import com.quantummd.quantumledger.service.event.StartRequestedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StartCommandTest {

    @Test
    void publishesStartRequestWithIncomingIdentity() {
        InternalEventBus eventBus = mock(InternalEventBus.class);
        StartCommand command = new StartCommand(eventBus);
        IncomingMessageDTO incoming = new IncomingMessageDTO(
                Channel.TELEGRAM,
                "123",
                "/start",
                true
        );
        when(eventBus.publish(any(StartRequestedEvent.class))).thenReturn("Bienvenido.");

        String response = command.execute(incoming);

        ArgumentCaptor<StartRequestedEvent> eventCaptor = ArgumentCaptor.forClass(StartRequestedEvent.class);
        verify(eventBus).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().channel()).isEqualTo(Channel.TELEGRAM);
        assertThat(eventCaptor.getValue().externalUserId()).isEqualTo("123");
        assertThat(response).isEqualTo("Bienvenido.");
    }
}
