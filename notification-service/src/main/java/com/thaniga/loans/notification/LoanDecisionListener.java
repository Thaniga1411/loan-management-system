package com.thaniga.loans.notification;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Turns each loan decision from Kafka into a notification for the customer. */
@Component
public class LoanDecisionListener {

    /** This service's own view of the event. New fields added by loan-service don't break it. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record LoanDecided(String eventId, Long loanId, Long customerId, String type, BigDecimal amount,
                       boolean approved, String remarks) { }

    private final NotificationRepository notifications;
    private final JsonMapper json;

    public LoanDecisionListener(NotificationRepository notifications, JsonMapper json) {
        this.notifications = notifications;
        this.json = json;
    }

    @KafkaListener(topics = "loan-decisions")
    void onDecision(String payload) {
        var event = json.readValue(payload, LoanDecided.class);
        // Kafka can deliver a message more than once. The unique event_id column backs up this check.
        if (notifications.existsByEventId(event.eventId())) {
            return;
        }
        String message = "Your %s loan of ₹%s was %s. Officer remarks: %s".formatted(
                event.type().toLowerCase(Locale.ROOT), event.amount().toPlainString(),
                event.approved() ? "approved" : "rejected", event.remarks());
        notifications.save(new Notification(event.eventId(), event.customerId(), event.loanId(), message));
    }
}
