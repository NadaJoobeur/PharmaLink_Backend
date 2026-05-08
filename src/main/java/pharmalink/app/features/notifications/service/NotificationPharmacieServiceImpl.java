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
// Creates, persists and broadcasts pharmacy notifications.
public class NotificationPharmacieServiceImpl implements NotificationPharmacieService {

    private final NotificationPharmacieRepository repository;
    private final NotificationMapper notificationMapper;
    private final NotificationStreamBroker notificationStreamBroker;
    private final NotificationStreamAudienceResolver audienceResolver;
    private final PushNotificationDispatcher pushNotificationDispatcher;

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
            // Un emitter SSE fermé ou expiré ne doit jamais interrompre la sauvegarde métier.
            log.warn(
                    "SSE publish failed for pharmacieId={} notificationId={} — skipped.",
                    pharmacie.getId(), savedNotification.getId(), sseException
            );
        }

        if (shouldDispatchPush(type)) {
            dispatchPushAfterCommit(pharmacie, response);
        }
    }

    // Excludes reclamation notifications from browser push dispatch.
    private boolean shouldDispatchPush(TypeNotificationPharmacie type) {
        return type != TypeNotificationPharmacie.RECLAMATION;
    }

    // Defers pharmacy push dispatch until the transaction is committed.
    private void dispatchPushAfterCommit(Pharmacie pharmacie, NotificationResponse notification) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    safeDispatchPharmacyPush(pharmacie, notification);
                }
            });
            return;
        }

        safeDispatchPharmacyPush(pharmacie, notification);
    }

    // Ensures a push failure never breaks the business action.
    private void safeDispatchPharmacyPush(Pharmacie pharmacie, NotificationResponse notification) {
        try {
            pushNotificationDispatcher.dispatchPharmacyNotification(pharmacie, notification);
        } catch (RuntimeException exception) {
            log.error(
                    "Pharmacy push dispatch failed after commit for pharmacyId={} notificationId={}.",
                    pharmacie != null ? pharmacie.getId() : null,
                    notification != null ? notification.getId() : null,
                    exception
            );
        }
    }
}
