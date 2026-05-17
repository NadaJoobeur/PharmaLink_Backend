package pharmalink.app.features.notifications.service;

import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.features.notifications.dto.NotificationResponse;

// Centralise la creation et la diffusion des notifications patient.
public interface PatientNotificationWriter {

    // Cree une notification patient liee a une réservation.
    NotificationResponse createReservationNotification(
            Patient patient,
            Long reservationId,
            String title,
            String message
    );
}
