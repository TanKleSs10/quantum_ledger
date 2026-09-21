package com.quantummd.quantumledger.service.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.dto.ChatDTOs.IncomingMessageDTO;
import com.quantummd.quantumledger.service.event.InternalEventBus;
import com.quantummd.quantumledger.service.event.StartRequestedEvent;
import org.springframework.stereotype.Component;

@Component
public class StartCommand implements ChatCommand{
    private static final Logger log = LoggerFactory.getLogger(StartCommand.class);
    private final InternalEventBus eventBus;

    public StartCommand(InternalEventBus eventBus) {
        this.eventBus = eventBus;
    }

    @Override
    public String execute(IncomingMessageDTO incoming) {
        log.debug("event=command_execution outcome=started command=/start channel={}", incoming.channel());

        return eventBus.publish(new StartRequestedEvent(incoming.channel(), incoming.externalUserId()));
    }
}
