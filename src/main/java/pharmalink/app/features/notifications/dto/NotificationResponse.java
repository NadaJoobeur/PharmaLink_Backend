package pharmalink.app.features.notifications.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

// Represents one notification returned by API with push metadata.
@Getter
@Builder
public class NotificationResponse {
    private Long id;
    private String title;
    private String message;
    private String details;
    private String type;
    private String category;
    private Boolean pushEligible;
    private Boolean read;
    private Long reservationId;
    private LocalDateTime createdAt;
}
