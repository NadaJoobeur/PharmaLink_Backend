package pharmalink.app.features.notifications.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.NotificationUtilisateur;
import pharmalink.app.features.notifications.dto.NotificationResponse;

@Component
// Maps notification entities to API response DTOs.
public class NotificationMapper {

// Converts one notification entity to API response shape.
    public NotificationResponse toResponse(NotificationPatient notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .type(notification.getType().name())
                .read(notification.getRead())
            .reservationId(notification.getReservationId())
                .createdAt(notification.getCreatedAt())
                .build();
    }

// Converts one account notification entity to API response shape.
    public NotificationResponse toResponse(NotificationUtilisateur notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .type(notification.getType().name())
                .read(notification.getRead())
                .reservationId(notification.getReservationId())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}