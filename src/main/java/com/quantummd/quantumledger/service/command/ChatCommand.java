package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;

public interface ChatCommand {
    String execute(IncomingMessageDTO incoming);
}
