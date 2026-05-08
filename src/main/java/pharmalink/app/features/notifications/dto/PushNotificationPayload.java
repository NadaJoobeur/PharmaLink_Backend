package pharmalink.app.features.notifications.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

// Defines the standard Web Push payload shared by patient and pharmacy staff.
@Getter
@Builder
public class PushNotificationPayload {
    private String title;
    private String body;
    private Long notificationId;
    private String type;
    private String role;
    private String targetUrl;
    private LocalDateTime createdAt;
}
