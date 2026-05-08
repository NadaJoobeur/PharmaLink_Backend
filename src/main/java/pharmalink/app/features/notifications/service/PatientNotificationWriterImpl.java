package pharmalink.app.features.notifications.service;

import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.TypeNotification;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.dto.NotificationStreamPayload;
import pharmalink.app.features.notifications.mapper.NotificationMapper;

@Service
@RequiredArgsConstructor
@Slf4j
// Cree, persiste et diffuse les notifications patient.
public class PatientNotificationWriterImpl implements PatientNotificationWriter {

    private final NotificationPatientRepository repository;
    private final NotificationMapper notificationMapper;
    private final NotificationStreamBroker notificationStreamBroker;
    private final NotificationStreamAudienceResolver audienceResolver;
    private final PushNotificationDispatcher pushNotificationDispatcher;

    @Override
    @Transactional
    // Cree une notification patient de reservation et la pousse en SSE.
    public NotificationResponse createReservationNotification(
            Patient patient,
            Long reservationId,
            String title,
            String message
    ) {
        NotificationPatient notification = new NotificationPatient();
        notification.setPatient(patient);
        notification.setType(TypeNotification.RESERVATION);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);
        notification.setReservationId(reservationId);

        NotificationPatient savedNotification = repository.save(notification);
        NotificationResponse response = notificationMapper.toResponse(savedNotification);
        long unreadCount = repository.countByPatientIdAndReadFalse(patient.getId());

        try {
            notificationStreamBroker.publish(
                    audienceResolver.patientChannel(patient.getId()),
                    "notification-created",
                    NotificationStreamPayload.builder()
                            .event("notification-created")
                            .notification(response)
                            .unreadCount(unreadCount)
                            .sentAt(LocalDateTime.now())
                            .build()
            );
        } catch (Exception sseException) {
            // Un emitter SSE fermé ou expiré ne doit jamais interrompre la sauvegarde métier.
            log.warn(
                    "SSE publish failed for patientId={} notificationId={} — skipped.",
                    patient.getId(), savedNotification.getId(), sseException
            );
        }

        dispatchPushAfterCommit(patient, response);

        return response;
    }

    // Defers patient push dispatch until the transaction is committed.
    private void dispatchPushAfterCommit(Patient patient, NotificationResponse notification) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    safeDispatchPatientPush(patient, notification);
                }
            });
            return;
        }

        safeDispatchPatientPush(patient, notification);
    }

    // Ensures a push failure never breaks the business action.
    private void safeDispatchPatientPush(Patient patient, NotificationResponse notification) {
        try {
            pushNotificationDispatcher.dispatchPatientNotification(patient, notification);
        } catch (RuntimeException exception) {
            log.error(
                    "Patient push dispatch failed after commit for patientId={} notificationId={}.",
                    patient != null ? patient.getId() : null,
                    notification != null ? notification.getId() : null,
                    exception
            );
        }
    }
}
