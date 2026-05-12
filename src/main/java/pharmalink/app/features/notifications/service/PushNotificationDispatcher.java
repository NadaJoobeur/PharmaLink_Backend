package pharmalink.app.features.notifications.service;

import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.notifications.dto.NotificationResponse;

// Dispatches Web Push notifications to the right subscribed devices.
public interface PushNotificationDispatcher {

    // Sends one eligible patient notification to all active patient devices.
    int dispatchPatientNotification(Patient patient, NotificationResponse notification);

    // Sends one eligible pharmacy notification to all active pharmacy staff devices.
    int dispatchPharmacyNotification(Pharmacie pharmacie, NotificationResponse notification);

    // Sends one eligible notification to a specific user, routing by role.
    int dispatchUserNotification(Utilisateur utilisateur, NotificationResponse notification);
}
