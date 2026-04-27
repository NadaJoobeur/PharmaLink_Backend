package pharmalink.app.features.notifications.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
// Exposes shared notification APIs.
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
// Returns notifications visible to the current authenticated user.
    public ResponseEntity<List<NotificationResponse>> getNotifications() {
        return ResponseEntity.ok(notificationService.getNotifications());
    }

    @PatchMapping("/{id}/read")
// Marks one notification as read.
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable String id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @PatchMapping("/read-all")
// Marks all notifications as read.
    public ResponseEntity<List<NotificationResponse>> markAllAsRead() {
        return ResponseEntity.ok(notificationService.markAllAsRead());
    }

    @DeleteMapping("/{id}")
// Deletes one notification for current authenticated user.
    public ResponseEntity<List<NotificationResponse>> delete(@PathVariable String id) {
        return ResponseEntity.ok(notificationService.deleteNotification(id));
    }
}