package pharmalink.app.features.notifications.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
// Exposes shared notification API — role dispatch handled in service layer.
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
// Returns notifications visible to the authenticated user.
    public ResponseEntity<List<NotificationResponse>> getNotifications() {
        return ResponseEntity.ok(notificationService.getNotifications());
    }

    @PatchMapping("/{id}/read")
// Marks one notification as read.
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable String id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }

    @PatchMapping("/read-all")
// Marks all notifications as read for the authenticated user.
    public ResponseEntity<Void> markAllRead() {
        notificationService.markAllRead();
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
// Deletes one notification.
    public ResponseEntity<Void> delete(@PathVariable String id) {
        notificationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}