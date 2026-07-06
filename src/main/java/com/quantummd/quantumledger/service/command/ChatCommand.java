package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.IncomingMessageDTO;

public interface ChatCommand {
    String execute(IncomingMessageDTO incoming);
}
