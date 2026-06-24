package pharmalink.app.features.notifications.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.notifications.model.NotificationCategory;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;
import pharmalink.app.domain.notifications.model.NotificationUtilisateur;
import pharmalink.app.features.notifications.dto.NotificationResponse;

@Component
// Maps notification entities to API response DTOs.
public class NotificationMapper {

    public NotificationResponse toResponse(NotificationPatient notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .details(null)
                .type(notification.getType().name())
                .category(toCategoryName(notification.getType().getCategory()))
                .pushEligible(notification.getType().isPushEligible())
                .read(notification.getRead())
                .reservationId(notification.getReservationId())
                .approvisionnementId(notification.getApprovisionnementId())
                .createdAt(notification.getCreatedAt())
                .build();
    }

    public NotificationResponse toResponseFromPharmacie(NotificationPharmacie notification) {
        NotificationCategory category = notification.getType() != null
                ? notification.getType().getCategory()
                : null;

        Long reservationId = category == NotificationCategory.RESERVATION
                ? notification.getReferenceId()
                : null;

        Long approvisionnementId = category == NotificationCategory.APPROVISIONNEMENT
                ? notification.getReferenceId()
                : null;

        return NotificationResponse.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .details(notification.getDetails())
                .type(notification.getType().name())
                .category(toCategoryName(category))
                .pushEligible(notification.getType().isPushEligible())
                .read(notification.getRead())
                .reservationId(reservationId)
                .approvisionnementId(approvisionnementId)
                .createdAt(notification.getCreatedAt())
                .build();
    }

    public NotificationResponse toResponse(NotificationUtilisateur notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .details(null)
                .type(notification.getType().name())
                .category(toCategoryName(notification.getType().getCategory()))
                .pushEligible(notification.getType().isPushEligible())
                .read(notification.getRead())
                .reservationId(notification.getReservationId())
                .createdAt(notification.getCreatedAt())
                .build();
    }

    private String toCategoryName(NotificationCategory category) {
        return category != null ? category.name() : null;
    }
}