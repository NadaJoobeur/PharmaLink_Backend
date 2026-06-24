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
// Creates, persists and publishes patient notifications.
public class PatientNotificationWriterImpl implements PatientNotificationWriter {

    private final NotificationPatientRepository repository;
    private final NotificationMapper notificationMapper;
    private final NotificationStreamBroker notificationStreamBroker;
    private final NotificationStreamAudienceResolver audienceResolver;
    private final AsyncPushSender asyncPushSender;

    @Override
    @Transactional
    public NotificationResponse createReservationNotification(
            Patient patient,
            Long reservationId,
            String title,
            String message
    ) {
        return createNotification(patient, TypeNotification.RESERVATION, reservationId, null, title, message);
    }

    @Override
    @Transactional
    public NotificationResponse createApprovisionnementNotification(
            Patient patient,
            Long approvisionnementId,
            String title,
            String message
    ) {
        return createNotification(patient, TypeNotification.APPROVISIONNEMENT, null, approvisionnementId, title, message);
    }

    private NotificationResponse createNotification(
            Patient patient,
            TypeNotification type,
            Long reservationId,
            Long approvisionnementId,
            String title,
            String message
    ) {
        NotificationPatient notification = new NotificationPatient();
        notification.setPatient(patient);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);
        notification.setReservationId(reservationId);
        notification.setApprovisionnementId(approvisionnementId);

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
            log.warn(
                    "SSE publish failed for patientId={} notificationId={} - skipped.",
                    patient.getId(), savedNotification.getId(), sseException
            );
        }

        schedulePushAfterCommit(patient, response);
        return response;
    }

    private void schedulePushAfterCommit(Patient patient, NotificationResponse notification) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    asyncPushSender.sendPatientPushAsync(patient, notification);
                }
            });
            return;
        }

        asyncPushSender.sendPatientPushAsync(patient, notification);
    }
}