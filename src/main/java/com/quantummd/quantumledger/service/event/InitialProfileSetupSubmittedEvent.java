package com.quantummd.quantumledger.service.event;

public record InitialProfileSetupSubmittedEvent(
        String channel,
        String externalUserId,
        String rawText
) implements InternalEvent<String> {
}
