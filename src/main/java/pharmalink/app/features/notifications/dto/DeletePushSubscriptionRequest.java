package pharmalink.app.features.notifications.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

// Carries the endpoint of the browser push subscription to remove.
@Getter
@Setter
public class DeletePushSubscriptionRequest {

    @NotBlank(message = "endpoint is required")
    private String endpoint;
}
