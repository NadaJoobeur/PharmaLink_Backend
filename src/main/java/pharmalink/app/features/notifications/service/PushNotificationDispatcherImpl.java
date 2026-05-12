package pharmalink.app.features.notifications.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.security.Security;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Subscription;
import org.apache.http.HttpResponse;
import org.apache.http.util.EntityUtils;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.stereotype.Service;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Pharmacien;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.AssistantRepository;
import pharmalink.app.domain.comptes.repository.PharmacienRepository;
import pharmalink.app.domain.notifications.model.PushSubscription;
import pharmalink.app.domain.notifications.repository.PushSubscriptionRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.notifications.config.PushProperties;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.dto.PushNotificationPayload;

// Sends Web Push notifications to saved browser subscriptions.
@Service
@RequiredArgsConstructor
@Slf4j
public class PushNotificationDispatcherImpl implements PushNotificationDispatcher {

    private final PushSubscriptionRepository pushSubscriptionRepository;
    private final PushNotificationPayloadFactory pushNotificationPayloadFactory;
    private final PharmacienRepository pharmacienRepository;
    private final AssistantRepository assistantRepository;
    private final PushProperties pushProperties;
    private final ObjectMapper objectMapper;

    private PushService pushService;

    @PostConstruct
    // Initializes the cryptography provider and the push service when configured.
    void init() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }

        if (!pushProperties.isConfigured()) {
            log.info("Web Push disabled or incomplete VAPID configuration.");
            return;
        }

        try {
            this.pushService = new PushService(
                    pushProperties.getVapidPublicKey(),
                    pushProperties.getVapidPrivateKey(),
                    pushProperties.getVapidSubject()
            );
        } catch (Exception exception) {
            log.error("Failed to initialize Web Push service.", exception);
            this.pushService = null;
        }
    }

    @Override
    // Sends one eligible patient notification to every active patient subscription.
    // Note: no @Transactional here — this method is called from afterCommit() where transaction
    // synchronization is still active. Starting a new @Transactional here would throw
    // IllegalStateException("Cannot activate transaction synchronization - already active").
    // Spring Data JPA repository methods carry their own @Transactional(readOnly = true).
    public int dispatchPatientNotification(Patient patient, NotificationResponse notification) {
        if (!canDispatch(notification) || !isEligibleRecipient(patient)) {
            return 0;
        }

        List<PushSubscription> subscriptions = pushSubscriptionRepository
                .findByUtilisateurIdAndEnabledTrueOrderByLastSeenAtDescCreatedAtDesc(patient.getId());

        if (subscriptions.isEmpty()) {
            return 0;
        }

        PushNotificationPayload payload = pushNotificationPayloadFactory.buildForPatient(notification);
        return dispatchToSubscriptions(subscriptions, payload);
    }

    @Override
    // Sends one eligible pharmacy notification to every active pharmacy staff subscription.
    // Note: no @Transactional — same reason as dispatchPatientNotification above.
    public int dispatchPharmacyNotification(Pharmacie pharmacie, NotificationResponse notification) {
        if (!canDispatch(notification) || pharmacie == null || pharmacie.getId() == null) {
            return 0;
        }

        List<Long> staffIds = resolveActivePharmacyStaffIds(pharmacie.getId());

        if (staffIds.isEmpty()) {
            return 0;
        }

        List<PushSubscription> subscriptions = pushSubscriptionRepository
                .findByUtilisateurIdInAndEnabledTrueOrderByLastSeenAtDescCreatedAtDesc(staffIds);

        int successCount = 0;

        for (PushSubscription subscription : subscriptions) {
            Role role = subscription.getRole();

            if (role != Role.PHARMACIEN && role != Role.ASSISTANT) {
                continue;
            }

            PushNotificationPayload payload =
                    pushNotificationPayloadFactory.buildForPharmacyStaff(notification, role);

            if (sendToSubscription(subscription, payload)) {
                successCount++;
            }
        }

        return successCount;
    }

    @Override
    // Sends one eligible notification to a specific user, routing the payload by role.
    // Note: no @Transactional — same reason as dispatchPatientNotification above.
    public int dispatchUserNotification(Utilisateur utilisateur, NotificationResponse notification) {
        if (!canDispatch(notification) || !isEligibleRecipient(utilisateur)) {
            return 0;
        }

        List<PushSubscription> subscriptions = pushSubscriptionRepository
                .findByUtilisateurIdAndEnabledTrueOrderByLastSeenAtDescCreatedAtDesc(utilisateur.getId());

        if (subscriptions.isEmpty()) {
            return 0;
        }

        Role role = utilisateur.getRole();
        PushNotificationPayload payload;

        if (role == Role.PATIENT) {
            payload = pushNotificationPayloadFactory.buildForPatient(notification);
        } else if (role == Role.PHARMACIEN || role == Role.ASSISTANT) {
            payload = pushNotificationPayloadFactory.buildForPharmacyStaff(notification, role);
        } else {
            return 0;
        }

        return dispatchToSubscriptions(subscriptions, payload);
    }

    // Checks whether the notification is eligible for Web Push dispatch.
    private boolean canDispatch(NotificationResponse notification) {
        return pushService != null
                && notification != null
                && Boolean.TRUE.equals(notification.getPushEligible());
    }

    // Filters recipients to active supported roles only.
    private boolean isEligibleRecipient(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() == null) {
            return false;
        }

        if (utilisateur.getStatut() != StatutUtilisateur.ACTIF) {
            return false;
        }

        return !Boolean.TRUE.equals(utilisateur.getSuspendedByPharmacy());
    }

    // Resolves the active pharmacist and assistants of one pharmacy.
    private List<Long> resolveActivePharmacyStaffIds(Long pharmacieId) {
        List<Pharmacien> pharmaciens = pharmacienRepository.findAllByPharmacieId(pharmacieId);
        List<Assistant> assistants = assistantRepository.findAllByPharmacieIdOrderByDateInscriptionDesc(pharmacieId);

        return java.util.stream.Stream.concat(pharmaciens.stream(), assistants.stream())
                .filter(this::isEligibleRecipient)
                .map(Utilisateur::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    // Sends one payload to all given subscriptions.
    private int dispatchToSubscriptions(
            List<PushSubscription> subscriptions,
            PushNotificationPayload payload
    ) {
        int successCount = 0;

        for (PushSubscription subscription : subscriptions) {
            if (sendToSubscription(subscription, payload)) {
                successCount++;
            }
        }

        return successCount;
    }

    // Sends one payload to one browser subscription.
    private boolean sendToSubscription(
            PushSubscription subscription,
            PushNotificationPayload payload
    ) {
        try {
            String payloadJson = objectMapper.writeValueAsString(payload);

            Subscription webPushSubscription = new Subscription(
                    subscription.getEndpoint(),
                    new Subscription.Keys(subscription.getP256dh(), subscription.getAuth())
            );

            Notification webPushNotification = new Notification(webPushSubscription, payloadJson);
            // AES128GCM forces RFC 8292 VAPID format (Authorization: vapid t=...,k=...)
            // instead of the old draft format (Crypto-Key: p256ecdsa=...) rejected by Chrome push servers.
            HttpResponse response = pushService.send(webPushNotification, Encoding.AES128GCM);
            int statusCode = response.getStatusLine().getStatusCode();

            if (statusCode >= 200 && statusCode < 300) {
                log.info(
                        "Web Push sent successfully for subscriptionId={} userId={} role={} notificationId={} type={}",
                        subscription.getId(),
                        subscription.getUtilisateur().getId(),
                        subscription.getRole().name(),
                        payload.getNotificationId(),
                        payload.getType()
                );
                return true;
            }

            if (statusCode == 404 || statusCode == 410) {
                disableInvalidSubscription(subscription);
            }

            String responseBody = "";
            try {
                if (response.getEntity() != null) {
                    responseBody = EntityUtils.toString(response.getEntity());
                }
            } catch (Exception ignored) {}

            log.warn(
                    "Web Push failed for subscriptionId={} userId={} role={} notificationId={} type={} status={} body={}",
                    subscription.getId(),
                    subscription.getUtilisateur().getId(),
                    subscription.getRole().name(),
                    payload.getNotificationId(),
                    payload.getType(),
                    statusCode,
                    responseBody
            );
            return false;
        } catch (Exception exception) {
            log.warn(
                    "Web Push send error for subscriptionId={} userId={} role={} notificationId={} type={}",
                    subscription.getId(),
                    subscription.getUtilisateur().getId(),
                    subscription.getRole().name(),
                    payload.getNotificationId(),
                    payload.getType(),
                    exception
            );
            return false;
        }
    }

    // Disables one invalid subscription returned by the push provider.
    private void disableInvalidSubscription(PushSubscription subscription) {
        subscription.setEnabled(Boolean.FALSE);
        pushSubscriptionRepository.save(subscription);

        log.info(
                "Push subscription disabled as invalid for subscriptionId={} userId={} role={} endpoint={}",
                subscription.getId(),
                subscription.getUtilisateur().getId(),
                subscription.getRole().name(),
                subscription.getEndpoint()
        );
    }
}
