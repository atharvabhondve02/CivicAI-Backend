
package com.civicai.controller;

import com.civicai.dto.NotificationResponse;
import com.civicai.service.NotificationService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getNotifications(
            Authentication authentication) {

        List<NotificationResponse> notifications =
                notificationService.getUserNotifications(
                                authentication.getName())
                        .stream()
                        .map(NotificationResponse::new)
                        .toList();

        return ResponseEntity.ok(notifications);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            Authentication authentication) {

        return ResponseEntity.ok(
                Map.of(
                        "unreadCount",
                        notificationService.getUnreadCount(
                                authentication.getName())
                )
        );
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Map<String, String>> markAsRead(
            Authentication authentication,
            @PathVariable Long id) {

        notificationService.markAsRead(
                authentication.getName(), id);

        return ResponseEntity.ok(
                Map.of("message", "Notification marked as read")
        );
    }

    @PutMapping("/read-all")
    public ResponseEntity<Map<String, String>> markAllAsRead(
            Authentication authentication) {

        notificationService.markAllAsRead(
                authentication.getName());

        return ResponseEntity.ok(
                Map.of("message", "All notifications marked as read")
        );
    }
}
