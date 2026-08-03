package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.repository.InboundEventReceiptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InboundEventService {
    private final InboundEventReceiptRepository repository;

    public InboundEventService(InboundEventReceiptRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public boolean claim(Channel channel, String externalEventId) {
        if (channel == null || externalEventId == null || externalEventId.isBlank()) {
            throw new IllegalArgumentException("El identificador del evento entrante es obligatorio.");
        }
        return repository.claim(channel.name(), externalEventId) == 1;
    }

    @Transactional
    public void markCompleted(Channel channel, String externalEventId) {
        repository.updateStatus(channel.name(), externalEventId, "COMPLETED");
    }

    @Transactional
    public void markFailed(Channel channel, String externalEventId) {
        repository.updateStatus(channel.name(), externalEventId, "FAILED");
    }
}
