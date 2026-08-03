package com.quantummd.quantumledger.repository;

import com.quantummd.quantumledger.entity.InboundEventReceipt;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface InboundEventReceiptRepository extends Repository<InboundEventReceipt, Long> {
    @Modifying
    @Query(value = """
            INSERT INTO inbound_event_receipts (
                channel, external_event_id, status, received_at, updated_at
            ) VALUES (
                :channel, :externalEventId, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            )
            ON CONFLICT (channel, external_event_id) DO UPDATE
            SET status = 'PROCESSING', updated_at = CURRENT_TIMESTAMP
            WHERE inbound_event_receipts.status = 'FAILED'
            """, nativeQuery = true)
    int claim(
            @Param("channel") String channel,
            @Param("externalEventId") String externalEventId
    );

    @Modifying
    @Query(value = """
            UPDATE inbound_event_receipts
            SET status = :status, updated_at = CURRENT_TIMESTAMP
            WHERE channel = :channel AND external_event_id = :externalEventId
            """, nativeQuery = true)
    int updateStatus(
            @Param("channel") String channel,
            @Param("externalEventId") String externalEventId,
            @Param("status") String status
    );
}
