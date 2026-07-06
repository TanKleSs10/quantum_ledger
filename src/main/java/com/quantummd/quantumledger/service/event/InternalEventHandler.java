package com.quantummd.quantumledger.service.event;

public interface InternalEventHandler<E extends InternalEvent<R>, R> {
    Class<E> eventType();

    R handle(E event);
}
