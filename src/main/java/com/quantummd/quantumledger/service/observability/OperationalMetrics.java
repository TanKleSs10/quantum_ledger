package com.quantummd.quantumledger.service.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class OperationalMetrics {
    private static final String INBOUND_METRIC = "quantum.ledger.inbound.events";
    private static final String REMINDER_METRIC = "quantum.ledger.draft.reminders";

    private final Counter inboundRejected;
    private final Counter inboundDuplicate;
    private final Counter inboundUnsupported;
    private final Counter inboundCompleted;
    private final Counter inboundFailed;
    private final Counter reminderSent;
    private final Counter reminderCancelled;
    private final Counter reminderFailed;

    public OperationalMetrics(MeterRegistry registry) {
        inboundRejected = counter(registry, INBOUND_METRIC, "rejected");
        inboundDuplicate = counter(registry, INBOUND_METRIC, "duplicate");
        inboundUnsupported = counter(registry, INBOUND_METRIC, "unsupported");
        inboundCompleted = counter(registry, INBOUND_METRIC, "completed");
        inboundFailed = counter(registry, INBOUND_METRIC, "failed");
        reminderSent = counter(registry, REMINDER_METRIC, "sent");
        reminderCancelled = counter(registry, REMINDER_METRIC, "cancelled");
        reminderFailed = counter(registry, REMINDER_METRIC, "failed");
    }

    public void inboundRejected() { inboundRejected.increment(); }
    public void inboundDuplicate() { inboundDuplicate.increment(); }
    public void inboundUnsupported() { inboundUnsupported.increment(); }
    public void inboundCompleted() { inboundCompleted.increment(); }
    public void inboundFailed() { inboundFailed.increment(); }
    public void reminderSent() { reminderSent.increment(); }
    public void reminderCancelled() { reminderCancelled.increment(); }
    public void reminderFailed() { reminderFailed.increment(); }

    private Counter counter(MeterRegistry registry, String name, String outcome) {
        return Counter.builder(name).tag("outcome", outcome).register(registry);
    }
}
