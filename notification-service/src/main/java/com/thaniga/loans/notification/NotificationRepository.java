package com.thaniga.loans.notification;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);
    List<Notification> findTop50ByCustomerIdOrderByIdDesc(Long customerId);
}
