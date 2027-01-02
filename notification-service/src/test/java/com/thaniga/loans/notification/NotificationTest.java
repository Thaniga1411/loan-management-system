package com.thaniga.loans.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.Map;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = {"loan-decisions", "loan-decisions-dlt"})
@ActiveProfiles("test")
class NotificationTest {

    @Autowired MockMvc mvc;
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired NotificationRepository notifications;
    @Autowired EmbeddedKafkaBroker broker;

    private static String event(String id, long customer, boolean approved) {
        return """
                {"eventId":"%s","loanId":5,"customerId":%d,"type":"HOME","amount":600000.00,"approved":%b,
                 "remarks":"Checked","addedLater":"ignored"}""".formatted(id, customer, approved);
    }

    @Test
    void eachDecisionBecomesOneNotificationForItsCustomer() throws Exception {
        kafka.send("loan-decisions", "5", event("e1", 7, true));
        kafka.send("loan-decisions", "5", event("e1", 7, true));
        kafka.send("loan-decisions", "5", event("e2", 8, false));
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(notifications.existsByEventId("e2")).isTrue());

        mvc.perform(get("/api/notifications").with(jwt().jwt(j -> j.subject("7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].message").value("Your home loan of ₹600000.00 was approved. Officer remarks: Checked"));
        mvc.perform(get("/api/notifications").with(jwt().jwt(j -> j.subject("8"))))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void anUnreadableMessageIsKeptAsideAndDoesNotBlockTheNextOne() {
        kafka.send("loan-decisions", "6", "not json");
        kafka.send("loan-decisions", "6", event("after-bad", 9, true));
        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(notifications.existsByEventId("after-bad")).isTrue());

        Map<String, Object> settings = KafkaTestUtils.consumerProps(broker, "dead-letter-check", false);
        settings.put("auto.offset.reset", "earliest");
        try (var consumer = new KafkaConsumer<>(settings, new StringDeserializer(), new StringDeserializer())) {
            broker.consumeFromAnEmbeddedTopic(consumer, "loan-decisions-dlt");
            assertThat(KafkaTestUtils.getSingleRecord(consumer, "loan-decisions-dlt", Duration.ofSeconds(20)).value())
                    .isEqualTo("not json");
        }
    }
}
