package com.thaniga.loans.notification;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String eventId;
    private Long customerId;
    private Long loanId;
    private String message;
    private Instant createdAt = Instant.now();

    protected Notification() { }

    public Notification(String eventId, Long customerId, Long loanId, String message) {
        this.eventId = eventId;
        this.customerId = customerId;
        this.loanId = loanId;
        this.message = message;
    }

    public Long getId() { return id; }
    public Long getLoanId() { return loanId; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
