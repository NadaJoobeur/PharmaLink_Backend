package pharmalink.app.features.notifications.service;

import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;
import pharmalink.app.domain.pharmacies.model.Pharmacie;

// Internal service — creates pharmacy notifications triggered by other services.
// Not exposed through any controller.
public interface NotificationPharmacieService {

    /** Creates a notification without detail or reference identifier. */
    void creerNotification(Pharmacie pharmacie, TypeNotificationPharmacie type,
                           String title, String message);

    /** Creates a notification with optional detail text and source reference. */
    void creerNotification(Pharmacie pharmacie, TypeNotificationPharmacie type,
                           String title, String message, String details, Long referenceId);
}