package pharmalink.app.features.notifications.service;

import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;
import pharmalink.app.domain.notifications.repository.NotificationPharmacieRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.dto.NotificationStreamPayload;
import pharmalink.app.features.notifications.mapper.NotificationMapper;

@Service
@RequiredArgsConstructor
// Creates, persists and broadcasts pharmacy notifications.
public class NotificationPharmacieServiceImpl implements NotificationPharmacieService {

    private final NotificationPharmacieRepository repository;
    private final NotificationMapper notificationMapper;
    private final NotificationStreamBroker notificationStreamBroker;
    private final NotificationStreamAudienceResolver audienceResolver;

    @Override
    @Transactional
    // Creates a notification without detail.
    public void creerNotification(
            Pharmacie pharmacie,
            TypeNotificationPharmacie type,
            String title,
            String message
    ) {
        creerNotification(pharmacie, type, title, message, null, null);
    }

    @Override
    @Transactional
    // Creates a notification and pushes it on the pharmacy SSE channel.
    public void creerNotification(
            Pharmacie pharmacie,
            TypeNotificationPharmacie type,
            String title,
            String message,
            String details,
            Long referenceId
    ) {
        NotificationPharmacie notif = new NotificationPharmacie();
        notif.setPharmacie(pharmacie);
        notif.setType(type);
        notif.setTitle(title);
        notif.setMessage(message);
        notif.setDetails(details);
        notif.setRead(false);
        notif.setReferenceId(referenceId);

        NotificationPharmacie savedNotification = repository.save(notif);
        NotificationResponse response = notificationMapper.toResponseFromPharmacie(savedNotification);
        long unreadCount = repository.countByPharmacieIdAndReadFalse(pharmacie.getId());

        notificationStreamBroker.publish(
                audienceResolver.pharmacyChannel(pharmacie.getId()),
                "notification-created",
                NotificationStreamPayload.builder()
                        .event("notification-created")
                        .notification(response)
                        .unreadCount(unreadCount)
                        .sentAt(LocalDateTime.now())
                        .build()
        );
    }
}
