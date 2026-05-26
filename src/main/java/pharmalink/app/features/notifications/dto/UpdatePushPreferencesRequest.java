package pharmalink.app.features.notifications.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Carries one partial update of the authenticated user's push preferences.
public class UpdatePushPreferencesRequest {

    private Boolean enabled;
    private Boolean promptDismissed;
}
