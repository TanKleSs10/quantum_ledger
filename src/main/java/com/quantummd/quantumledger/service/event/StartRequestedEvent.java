package com.quantummd.quantumledger.service.event;

import com.quantummd.quantumledger.entity.Channel;

public record StartRequestedEvent(Channel channel, String externalUserId) implements InternalEvent<String> {
}
