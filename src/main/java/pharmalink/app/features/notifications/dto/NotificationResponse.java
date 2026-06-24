package pharmalink.app.features.notifications.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents one notification returned by API with push metadata.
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
    private Long approvisionnementId;
    private LocalDateTime createdAt;
}