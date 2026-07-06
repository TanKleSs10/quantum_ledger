package com.quantummd.quantumledger.service.event;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class InternalEventBus {
    private final Map<Class<?>, InternalEventHandler<?, ?>> handlers = new HashMap<>();

    public InternalEventBus(List<InternalEventHandler<?, ?>> handlers) {
        for (InternalEventHandler<?, ?> handler : handlers) {
            this.handlers.put(handler.eventType(), handler);
        }
    }

    public <R> R publish(InternalEvent<R> event) {
        InternalEventHandler<InternalEvent<R>, R> handler = findHandler(event);

        return handler.handle(event);
    }

    @SuppressWarnings("unchecked")
    private <R> InternalEventHandler<InternalEvent<R>, R> findHandler(InternalEvent<R> event) {
        InternalEventHandler<?, ?> handler = handlers.get(event.getClass());
        if (handler == null) {
            throw new IllegalStateException("No handler registered for event: " + event.getClass().getSimpleName());
        }

        return (InternalEventHandler<InternalEvent<R>, R>) handler;
    }
}
