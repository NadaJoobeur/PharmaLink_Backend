package pharmalink.app.features.notifications.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Exposes the authenticated user's push preference state stored in the database.
public class PushPreferencesResponse {

    private boolean enabled;
    private boolean promptDismissed;
}
