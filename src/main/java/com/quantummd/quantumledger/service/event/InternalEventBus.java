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
        System.out.println("[InternalEventBus] publishing event=" + event.getClass().getSimpleName());
        InternalEventHandler<InternalEvent<R>, R> handler = findHandler(event);

        R response = handler.handle(event);
        System.out.println("[InternalEventBus] event handled=" + event.getClass().getSimpleName());
        return response;
    }

    @SuppressWarnings("unchecked")
    private <R> InternalEventHandler<InternalEvent<R>, R> findHandler(InternalEvent<R> event) {
        InternalEventHandler<?, ?> handler = handlers.get(event.getClass());
        if (handler == null) {
            System.out.println("[InternalEventBus] handler not found for event=" + event.getClass().getSimpleName());
            throw new IllegalStateException("No handler registered for event: " + event.getClass().getSimpleName());
        }

        System.out.println("[InternalEventBus] handler found for event=" + event.getClass().getSimpleName());
        return (InternalEventHandler<InternalEvent<R>, R>) handler;
    }
}
