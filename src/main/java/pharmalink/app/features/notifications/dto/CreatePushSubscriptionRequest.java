package pharmalink.app.features.notifications.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

// Carries the browser push subscription payload sent by the frontend.
@Getter
@Setter
public class CreatePushSubscriptionRequest {

    @NotBlank(message = "endpoint is required")
    private String endpoint;

    @NotBlank(message = "p256dh is required")
    private String p256dh;

    @NotBlank(message = "auth is required")
    private String auth;

    private String userAgent;
}
