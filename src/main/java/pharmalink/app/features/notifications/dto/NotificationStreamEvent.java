package pharmalink.app.features.notifications.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Transporte un evenement SSE de notification.
public class NotificationStreamEvent {

    private String event;
    private String message;
    private LocalDateTime sentAt;
}
