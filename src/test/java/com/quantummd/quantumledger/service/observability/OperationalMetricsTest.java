package com.quantummd.quantumledger.service.observability;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OperationalMetricsTest {
    @Test
    void recordsOnlyFixedOperationalOutcomes() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        OperationalMetrics metrics = new OperationalMetrics(registry);

        metrics.inboundCompleted();
        metrics.reminderFailed();

        assertThat(registry.counter(
                "quantum.ledger.inbound.events", "outcome", "completed"
        ).count()).isEqualTo(1);
        assertThat(registry.counter(
                "quantum.ledger.draft.reminders", "outcome", "failed"
        ).count()).isEqualTo(1);
    }
}
