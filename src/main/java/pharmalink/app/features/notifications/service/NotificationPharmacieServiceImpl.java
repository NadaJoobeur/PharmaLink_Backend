package pharmalink.app.features.notifications.service;

import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;
import pharmalink.app.domain.notifications.repository.NotificationPharmacieRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.dto.NotificationStreamPayload;
import pharmalink.app.features.notifications.mapper.NotificationMapper;

@Service
@RequiredArgsConstructor
@Slf4j
// Crée, persiste et diffuse les notifications pharmacie.
public class NotificationPharmacieServiceImpl implements NotificationPharmacieService {

    private final NotificationPharmacieRepository repository;
    private final NotificationMapper notificationMapper;
    private final NotificationStreamBroker notificationStreamBroker;
    private final NotificationStreamAudienceResolver audienceResolver;
    // Bean dédié à l'envoi async — @Async ne fonctionne que via un bean externe.
    private final AsyncPushSender asyncPushSender;

    @Override
    @Transactional
    // Crée une notification sans détail.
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
    // Crée une notification et la pousse sur le canal SSE de la pharmacie.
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

        try {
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
        } catch (Exception sseException) {
            log.warn(
                    "SSE publish failed for pharmacieId={} notificationId={} — skipped.",
                    pharmacie.getId(), savedNotification.getId(), sseException
            );
        }

        schedulePushAfterCommit(pharmacie, response);
    }

    // Enregistre un hook afterCommit qui délègue l'envoi push à un thread async.
    // afterCommit s'exécute sur le thread HTTP — on sort immédiatement grâce à @Async.
    private void schedulePushAfterCommit(Pharmacie pharmacie, NotificationResponse notification) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    asyncPushSender.sendPharmacyPushAsync(pharmacie, notification);
                }
            });
            return;
        }

        asyncPushSender.sendPharmacyPushAsync(pharmacie, notification);
    }
}