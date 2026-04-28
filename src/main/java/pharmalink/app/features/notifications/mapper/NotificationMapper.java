package pharmalink.app.features.notifications.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;
import pharmalink.app.domain.notifications.model.NotificationUtilisateur;
import pharmalink.app.features.notifications.dto.NotificationResponse;

@Component
// Maps notification entities to API response DTOs — supports both patient and pharmacy types.
public class NotificationMapper {

    // Converts one patient notification entity to API response shape.
    public NotificationResponse toResponse(NotificationPatient notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .details(null)
                .type(notification.getType().name())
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
                .type(notification.getType().name())
                .read(notification.getRead())
                .reservationId(notification.getReservationId())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}