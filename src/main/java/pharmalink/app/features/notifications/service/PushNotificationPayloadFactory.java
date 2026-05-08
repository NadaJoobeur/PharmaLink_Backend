package pharmalink.app.features.notifications.service;

import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.dto.PushNotificationPayload;

// Builds the standard Web Push payload from existing notification DTOs.
public interface PushNotificationPayloadFactory {

    // Builds the payload for a patient notification.
    PushNotificationPayload buildForPatient(NotificationResponse notification);

    // Builds the payload for a pharmacy staff notification.
    PushNotificationPayload buildForPharmacyStaff(NotificationResponse notification, Role role);
}

