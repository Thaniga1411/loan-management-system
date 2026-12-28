package com.thaniga.loans.loan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {"app.outbox-enabled=true", "spring.kafka.consumer.auto-offset-reset=earliest",
        "spring.datasource.url=jdbc:h2:mem:outbox;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}"})
@EmbeddedKafka(partitions = 1, topics = LoanDecided.TOPIC)
@ActiveProfiles("test")
class OutboxTest {

    private static final BlockingQueue<String> RECEIVED = new LinkedBlockingQueue<>();

    @TestConfiguration
    static class Receiver {
        @KafkaListener(topics = LoanDecided.TOPIC, groupId = "test")
        void receive(String payload) {
            RECEIVED.add(payload);
        }
    }

    @Autowired LoanRepository loans;
    @Autowired LoanService service;
    @Autowired OutboxRepository outbox;

    @Test
    void aDecisionReachesKafkaOnce() throws Exception {
        var loan = loans.save(new Loan(7L, "Asha", new BigDecimal("50000"), LoanType.PERSONAL,
                new BigDecimal("60000"), 12, "Laptop"));
        service.decide(loan.getId(), 1L, new LoanDtos.DecisionRequest(true, "Checked"));

        assertThat(RECEIVED.poll(30, TimeUnit.SECONDS)).contains("\"customerId\":7", "\"approved\":true", "Checked");
        await().untilAsserted(() -> assertThat(outbox.findTop50BySentAtIsNullOrderById()).isEmpty());
        assertThat(RECEIVED.poll(2, TimeUnit.SECONDS)).isNull();
    }
}
