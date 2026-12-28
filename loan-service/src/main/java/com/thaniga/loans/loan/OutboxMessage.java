package com.thaniga.loans.loan;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** An event waiting to go to Kafka. It is saved in the same transaction as the decision it describes. */
@Entity
@Table(name = "outbox")
public class OutboxMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String eventKey;
    private String payload;
    private Instant createdAt = Instant.now();
    private Instant sentAt;

    protected OutboxMessage() { }

    public OutboxMessage(String eventKey, String payload) {
        this.eventKey = eventKey;
        this.payload = payload;
    }

    void markSent() {
        this.sentAt = Instant.now();
    }

    public String getEventKey() { return eventKey; }
    public String getPayload() { return payload; }
    public Instant getSentAt() { return sentAt; }
}
