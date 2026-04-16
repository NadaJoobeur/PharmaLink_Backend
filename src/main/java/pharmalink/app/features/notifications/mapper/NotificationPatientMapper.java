package pharmalink.app.features.notifications.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.features.notifications.dto.NotificationPatientResponse;

@Component
// Maps notification entities to patient response DTOs.
public class NotificationPatientMapper {

// Converts one notification entity to API response shape.
    public NotificationPatientResponse toResponse(NotificationPatient notification) {
        return NotificationPatientResponse.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .type(notification.getType().name())
                .read(notification.getRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}


