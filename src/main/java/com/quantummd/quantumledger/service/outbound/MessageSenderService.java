package com.quantummd.quantumledger.service.outbound;

import com.quantummd.quantumledger.entity.Channel;

public interface MessageSenderService {

    void send(Channel channel, String externalUserId, String text);
}
