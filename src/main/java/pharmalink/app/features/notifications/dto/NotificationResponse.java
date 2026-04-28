package pharmalink.app.features.notifications.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents one notification returned by API — shared by patient and pharmacy responses.
public class NotificationResponse {
    private Long   id;
    private String title;
    private String message;
    private String details;      // ← ajouté
    private String type;
    private Boolean read;
    private Long   reservationId;
    private LocalDateTime createdAt;
}