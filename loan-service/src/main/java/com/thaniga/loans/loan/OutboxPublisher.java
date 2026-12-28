package com.thaniga.loans.loan;

import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sends waiting events to Kafka. If Kafka is down they stay in the table and are tried again, so none are lost.
 * A crash between sending and marking can send one twice, which is why the receiver checks eventId.
 */
@Component
@ConditionalOnProperty("app.outbox-enabled")
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;

    public OutboxPublisher(OutboxRepository outbox, KafkaTemplate<String, String> kafka) {
        this.outbox = outbox;
        this.kafka = kafka;
    }

    @Scheduled(fixedDelay = 1000)
    void sendWaiting() {
        for (OutboxMessage message : outbox.findTop50BySentAtIsNullOrderById()) {
            try {
                // Wait for Kafka to confirm before marking the message as sent.
                kafka.send(LoanDecided.TOPIC, message.getEventKey(), message.getPayload()).get(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.warn("Kafka is unavailable, will try again: {}", e.toString());
                return;
            }
            message.markSent();
            outbox.save(message);
        }
    }

    @Configuration
    @EnableScheduling
    static class SchedulingConfig { }
}
