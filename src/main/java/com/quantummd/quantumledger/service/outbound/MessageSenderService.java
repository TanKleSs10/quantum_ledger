package com.quantummd.quantumledger.service.outbound;

public interface MessageSenderService {

    void send(String channel, String externalUserId, String text);
}
