package com.souvaniksaha.banking.common;

import java.time.Instant;

public record DomainEvent<T>(
        String eventId,
        String eventType,
        String aggregateId,
        String correlationId,
        Instant occurredAt,
        T payload
) {
}
