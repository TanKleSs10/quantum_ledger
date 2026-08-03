package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.repository.InboundEventReceiptRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InboundEventServiceTest {
    private final InboundEventReceiptRepository repository = mock(InboundEventReceiptRepository.class);
    private final InboundEventService service = new InboundEventService(repository);

    @Test
    void reportsWhetherEventWasClaimed() {
        when(repository.claim("TELEGRAM", "update:123")).thenReturn(1);

        assertThat(service.claim(Channel.TELEGRAM, "update:123")).isTrue();
    }

    @Test
    void marksCompletedEvent() {
        service.markCompleted(Channel.TELEGRAM, "update:123");

        verify(repository).updateStatus("TELEGRAM", "update:123", "COMPLETED");
    }
}
