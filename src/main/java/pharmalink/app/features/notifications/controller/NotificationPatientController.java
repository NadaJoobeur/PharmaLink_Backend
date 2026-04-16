package pharmalink.app.features.notifications.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.notifications.dto.NotificationPatientResponse;
import pharmalink.app.features.notifications.service.NotificationPatientService;

@RestController
@RequestMapping("/api/patient/notifications")
@RequiredArgsConstructor
// Exposes patient notification APIs.
public class NotificationPatientController {

    private final NotificationPatientService notificationService;

    @GetMapping
// Returns notifications for the current patient.
    public ResponseEntity<List<NotificationPatientResponse>> getNotifications() {
        return ResponseEntity.ok(notificationService.getNotifications());
    }

    @PatchMapping("/{id}/read")
// Marks one patient notification as read.
    public ResponseEntity<NotificationPatientResponse> markAsRead(@PathVariable String id) {
        return ResponseEntity.ok(notificationService.markAsRead(id));
    }
}


