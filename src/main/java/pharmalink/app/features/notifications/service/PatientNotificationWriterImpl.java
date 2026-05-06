package pharmalink.app.features.notifications.service;

import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.TypeNotification;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.dto.NotificationStreamPayload;
import pharmalink.app.features.notifications.mapper.NotificationMapper;

@Service
@RequiredArgsConstructor
// Cree, persiste et diffuse les notifications patient.
public class PatientNotificationWriterImpl implements PatientNotificationWriter {

    private final NotificationPatientRepository repository;
    private final NotificationMapper notificationMapper;
    private final NotificationStreamBroker notificationStreamBroker;
    private final NotificationStreamAudienceResolver audienceResolver;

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

        return response;
    }
}
