package com.quantummd.quantumledger.service.command;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.service.event.InternalEventBus;
import com.quantummd.quantumledger.service.event.StartRequestedEvent;
import org.springframework.stereotype.Component;

@Component
public class StartCommand implements ChatCommand{
    private final InternalEventBus eventBus;

    public StartCommand(InternalEventBus eventBus) {
        this.eventBus = eventBus;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        System.out.println("[StartCommand] executing /start for channel="
                + incoming.channel()
                + ", externalUserId=" + incoming.externalUserId());

        String response = eventBus.publish(new StartRequestedEvent(incoming.channel(), incoming.externalUserId()));
        System.out.println("[StartCommand] response='" + response + "'");
        return response;
    }
}
