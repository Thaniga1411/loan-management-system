package com.thaniga.loans.notification;

import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {

    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    /** Always the signed-in user's own notifications. */
    @GetMapping("/api/notifications")
    List<Notification> mine(Authentication auth) {
        return notifications.findTop50ByCustomerIdOrderByIdDesc(Long.valueOf(auth.getName()));
    }
}
