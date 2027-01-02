package com.thaniga.loans.notification;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;
import tools.jackson.core.JacksonException;

/**
 * What happens when a message can't be processed. Short problems, such as a database restart, are retried for about
 * a minute. After that the message moves to the "loan-decisions-dlt" topic, where it can be inspected and sent again,
 * and the listener carries on with the next one.
 */
@Configuration
public class KafkaErrorConfig {

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> kafka) {
        var waits = new ExponentialBackOff(1000, 2);
        waits.setMaxElapsedTime(60_000);
        var handler = new DefaultErrorHandler(new DeadLetterPublishingRecoverer(kafka), waits);
        // Trying again can't fix a message that isn't valid JSON or has missing fields.
        handler.addNotRetryableExceptions(JacksonException.class, NullPointerException.class);
        return handler;
    }
}
