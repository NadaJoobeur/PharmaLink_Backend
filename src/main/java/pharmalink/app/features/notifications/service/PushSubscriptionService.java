package pharmalink.app.features.notifications.service;

import java.util.List;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.notifications.dto.CreatePushSubscriptionRequest;
import pharmalink.app.features.notifications.dto.DeletePushSubscriptionRequest;
import pharmalink.app.features.notifications.dto.PushPreferencesResponse;
import pharmalink.app.features.notifications.dto.PushSubscriptionResponse;
import pharmalink.app.features.notifications.dto.UpdatePushPreferencesRequest;

// Handles push subscription management for the authenticated user.
public interface PushSubscriptionService {

    // Creates or refreshes one push subscription for the current user.
    PushSubscriptionResponse saveCurrentUserSubscription(CreatePushSubscriptionRequest request);

    // Returns all push subscriptions linked to the current user.
    List<PushSubscriptionResponse> getCurrentUserSubscriptions();

    // Returns the push preference state linked to the current user.
    PushPreferencesResponse getCurrentUserPreferences();

    // Updates the push preference state linked to the current user.
    PushPreferencesResponse updateCurrentUserPreferences(UpdatePushPreferencesRequest request);

    // Disables one push subscription linked to the current user.
    MessageResponse disableCurrentUserSubscription(DeletePushSubscriptionRequest request);

    // Deletes one push subscription linked to the current user.
    MessageResponse deleteCurrentUserSubscription(DeletePushSubscriptionRequest request);
}
