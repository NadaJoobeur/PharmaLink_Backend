package pharmalink.app.features.notifications.service;

import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.features.notifications.dto.NotificationResponse;

// Centralises patient-notification creation and delivery.
public interface PatientNotificationWriter {

    NotificationResponse createReservationNotification(
            Patient patient,
            Long reservationId,
            String title,
            String message
    );

    NotificationResponse createApprovisionnementNotification(
            Patient patient,
            Long approvisionnementId,
            String title,
            String message
    );
}