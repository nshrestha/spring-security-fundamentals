package com.souvaniksaha.banking.account;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "processed_events")
class ProcessedEvent {
    @Id
    private String eventId;

    @Column(nullable = false)
    private Instant processedAt;

    protected ProcessedEvent() {
    }

    ProcessedEvent(String eventId, Instant processedAt) {
        this.eventId = eventId;
        this.processedAt = processedAt;
    }
}
