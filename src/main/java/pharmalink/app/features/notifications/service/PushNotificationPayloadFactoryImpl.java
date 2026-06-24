package pharmalink.app.features.notifications.service;

import java.util.Set;
import org.springframework.stereotype.Service;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.dto.PushNotificationPayload;

// Builds the standard Web Push payload using the current notification logic.
@Service
public class PushNotificationPayloadFactoryImpl implements PushNotificationPayloadFactory {

    private static final String PATIENT_NOTIFICATIONS_URL = "/patient/notifications";
    private static final String PHARMACY_NOTIFICATIONS_URL = "/pharmacy/notifications";
    private static final String PHARMACY_STOCK_URL = "/pharmacy/stock";
    private static final String PHARMACY_APPROVISIONNEMENTS_URL = "/pharmacy/approvisionnements";

    private static final Set<String> PHARMACY_RESERVATION_TYPES = Set.of(
            "RESERVATION_EN_ATTENTE",
            "RESERVATION_CONFIRMEE",
            "RESERVATION_EXPIREE",
            "RESERVATION_ANNULEE"
    );

    private static final Set<String> PHARMACY_STOCK_TYPES = Set.of(
            "STOCK_FAIBLE",
            "STOCK_RUPTURE"
    );

    private static final Set<String> PHARMACY_RECLAMATION_TYPES = Set.of(
            "RECLAMATION"
    );

    @Override
    public PushNotificationPayload buildForPatient(NotificationResponse notification) {
        requireNotification(notification);

        return PushNotificationPayload.builder()
                .title(notification.getTitle())
                .body(notification.getMessage())
                .notificationId(notification.getId())
                .type(notification.getType())
                .role(Role.PATIENT.name())
                .targetUrl(resolvePatientTargetUrl(notification))
                .referenceId(resolveReferenceId(notification))
                .reservationId(notification.getReservationId())
                .approvisionnementId(notification.getApprovisionnementId())
                .createdAt(notification.getCreatedAt())
                .build();
    }

    @Override
    public PushNotificationPayload buildForPharmacyStaff(NotificationResponse notification, Role role) {
        requireNotification(notification);
        requireSupportedPharmacyRole(role);

        return PushNotificationPayload.builder()
                .title(notification.getTitle())
                .body(notification.getMessage())
                .notificationId(notification.getId())
                .type(notification.getType())
                .role(role.name())
                .targetUrl(resolvePharmacyTargetUrl(notification))
                .referenceId(resolveReferenceId(notification))
                .reservationId(notification.getReservationId())
                .approvisionnementId(notification.getApprovisionnementId())
                .createdAt(notification.getCreatedAt())
                .build();
    }

    private void requireNotification(NotificationResponse notification) {
        if (notification == null) {
            throw new IllegalArgumentException("notification is required");
        }
    }

    private void requireSupportedPharmacyRole(Role role) {
        if (role != Role.PHARMACIEN && role != Role.ASSISTANT) {
            throw new IllegalArgumentException("role must be PHARMACIEN or ASSISTANT");
        }
    }

    private String resolvePatientTargetUrl(NotificationResponse notification) {
        if ("RESERVATION".equals(notification.getType()) && notification.getReservationId() != null) {
            return "/patient/reservation/" + notification.getReservationId();
        }

        if ("APPROVISIONNEMENT".equals(notification.getType()) && notification.getId() != null) {
            return PATIENT_NOTIFICATIONS_URL + "?notificationId=" + notification.getId();
        }

        if ("ALERT".equals(notification.getType()) && notification.getReservationId() != null) {
            return "/patient/submit-claim?history=open&highlight=" + notification.getReservationId();
        }

        if (notification.getId() != null) {
            return PATIENT_NOTIFICATIONS_URL + "?notificationId=" + notification.getId();
        }

        return PATIENT_NOTIFICATIONS_URL;
    }

    private String resolvePharmacyTargetUrl(NotificationResponse notification) {
        String type = notification.getType();

        if (type != null && PHARMACY_RESERVATION_TYPES.contains(type) && notification.getReservationId() != null) {
            return "/pharmacy/reservations/" + notification.getReservationId();
        }

        if ("APPROVISIONNEMENT_EN_ATTENTE".equals(type) && notification.getApprovisionnementId() != null) {
            return PHARMACY_APPROVISIONNEMENTS_URL + "?approvisionnementId=" + notification.getApprovisionnementId();
        }

        if (type != null && PHARMACY_STOCK_TYPES.contains(type)) {
            return PHARMACY_STOCK_URL;
        }

        if (type != null && PHARMACY_RECLAMATION_TYPES.contains(type) && notification.getReservationId() != null) {
            return "/pharmacy/reclamations?history=open&highlight=" + notification.getReservationId();
        }

        if (notification.getId() != null) {
            return PHARMACY_NOTIFICATIONS_URL + "?notificationId=" + notification.getId();
        }

        return PHARMACY_NOTIFICATIONS_URL;
    }

    private Long resolveReferenceId(NotificationResponse notification) {
        if (notification.getApprovisionnementId() != null) {
            return notification.getApprovisionnementId();
        }

        return notification.getReservationId();
    }
}