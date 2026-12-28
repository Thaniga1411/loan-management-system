package com.thaniga.loans.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}")
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = "loan-decisions")
@ActiveProfiles("test")
class NotificationTest {

    @Autowired MockMvc mvc;
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired NotificationRepository notifications;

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
}
