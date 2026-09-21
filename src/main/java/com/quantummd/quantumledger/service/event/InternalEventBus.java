package com.quantummd.quantumledger.service.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class InternalEventBus {
    private static final Logger log = LoggerFactory.getLogger(InternalEventBus.class);
    private final Map<Class<?>, InternalEventHandler<?, ?>> handlers = new HashMap<>();

    public InternalEventBus(List<InternalEventHandler<?, ?>> handlers) {
        for (InternalEventHandler<?, ?> handler : handlers) {
            this.handlers.put(handler.eventType(), handler);
        }
    }

    public <R> R publish(InternalEvent<R> event) {
        log.debug("event=internal_event outcome=publishing eventType={}", event.getClass().getSimpleName());
        InternalEventHandler<InternalEvent<R>, R> handler = findHandler(event);

        R response = handler.handle(event);
        log.debug("event=internal_event outcome=handled eventType={}", event.getClass().getSimpleName());
        return response;
    }

    @SuppressWarnings("unchecked")
    private <R> InternalEventHandler<InternalEvent<R>, R> findHandler(InternalEvent<R> event) {
        InternalEventHandler<?, ?> handler = handlers.get(event.getClass());
        if (handler == null) {
            log.error("event=internal_event outcome=handler_missing eventType={}",
                    event.getClass().getSimpleName());
            throw new IllegalStateException("No handler registered for event: " + event.getClass().getSimpleName());
        }

        log.debug("event=internal_event outcome=handler_found eventType={}",
                event.getClass().getSimpleName());
        return (InternalEventHandler<InternalEvent<R>, R>) handler;
    }
}
