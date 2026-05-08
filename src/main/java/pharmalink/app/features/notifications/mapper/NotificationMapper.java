package pharmalink.app.features.notifications.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.notifications.model.NotificationCategory;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;
import pharmalink.app.domain.notifications.model.NotificationUtilisateur;
import pharmalink.app.features.notifications.dto.NotificationResponse;

// Maps notification entities to API response DTOs.
@Component
public class NotificationMapper {

    // Converts one patient notification entity to API response shape.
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
                .createdAt(notification.getCreatedAt())
                .build();
    }

    // Converts one pharmacy notification entity to API response shape.
    public NotificationResponse toResponseFromPharmacie(NotificationPharmacie notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .details(notification.getDetails())
                .type(notification.getType().name())
                .category(toCategoryName(notification.getType().getCategory()))
                .pushEligible(notification.getType().isPushEligible())
                .read(notification.getRead())
                .reservationId(notification.getReferenceId())
                .createdAt(notification.getCreatedAt())
                .build();
    }

    // Converts one account notification entity to API response shape.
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

    // Returns the category name or null when no business category exists.
    private String toCategoryName(NotificationCategory category) {
        return category != null ? category.name() : null;
    }
}
