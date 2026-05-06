package pharmalink.app.features.notifications.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Transporte une notification SSE complete.
public class NotificationStreamPayload {

    private String event;
    private NotificationResponse notification;
    private long unreadCount;
    private LocalDateTime sentAt;
}
