package pharmalink.app.features.notifications.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

// Exposes one push subscription linked to the authenticated user.
@Getter
@Builder
public class PushSubscriptionResponse {
    private Long id;
    private String role;
    private String endpoint;
    private Boolean enabled;
    private String userAgent;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime lastSeenAt;
}
