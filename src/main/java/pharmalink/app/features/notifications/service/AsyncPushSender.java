package pharmalink.app.features.notifications.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.notifications.dto.NotificationResponse;

@Service
@RequiredArgsConstructor
@Slf4j
// Exécute l'envoi Web Push sur un thread dédié — découple le dispatch du thread HTTP.
public class AsyncPushSender {

    private final PushNotificationDispatcher pushNotificationDispatcher;
    private final UtilisateurRepository utilisateurRepository;

    @Async
    // Envoie la push patient sur un thread séparé — ne bloque jamais le thread appelant.
    public void sendPatientPushAsync(Patient patient, NotificationResponse notification) {
        try {
            pushNotificationDispatcher.dispatchPatientNotification(patient, notification);
        } catch (RuntimeException exception) {
            log.error(
                    "Patient push dispatch failed asynchronously for patientId={} notificationId={}.",
                    patient != null ? patient.getId() : null,
                    notification != null ? notification.getId() : null,
                    exception
            );
        }
    }

    @Async
    // Envoie la push pharmacie sur un thread séparé — ne bloque jamais le thread appelant.
    public void sendPharmacyPushAsync(Pharmacie pharmacie, NotificationResponse notification) {
        try {
            pushNotificationDispatcher.dispatchPharmacyNotification(pharmacie, notification);
        } catch (RuntimeException exception) {
            log.error(
                    "Pharmacy push dispatch failed asynchronously for pharmacieId={} notificationId={}.",
                    pharmacie != null ? pharmacie.getId() : null,
                    notification != null ? notification.getId() : null,
                    exception
            );
        }
    }

    @Async
    // Envoie la push à un utilisateur spécifique — routing par rôle, thread séparé.
    public void sendUserPushAsync(Long utilisateurId, NotificationResponse notification) {
        try {
            if (utilisateurId == null) {
                return;
            }

            utilisateurRepository.findById(utilisateurId)
                    .ifPresent(utilisateur ->
                            pushNotificationDispatcher.dispatchUserNotification(utilisateur, notification)
                    );
        } catch (RuntimeException exception) {
            log.error(
                    "User push dispatch failed asynchronously for userId={} notificationId={}.",
                    utilisateurId,
                    notification != null ? notification.getId() : null,
                    exception
            );
        }
    }
}
