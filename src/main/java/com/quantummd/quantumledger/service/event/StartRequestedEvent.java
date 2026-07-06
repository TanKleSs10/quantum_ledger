package com.quantummd.quantumledger.service.event;

public record StartRequestedEvent(String channel, String externalUserId) implements InternalEvent<String> {
}
