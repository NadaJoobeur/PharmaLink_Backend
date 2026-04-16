package pharmalink.app.features.notifications.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.features.notifications.dto.NotificationPatientResponse;
import pharmalink.app.features.notifications.mapper.NotificationPatientMapper;
import pharmalink.app.features.shared.service.ProviderPatientConnecte;

@Service
@RequiredArgsConstructor
// Implements notification retrieval and read-marking logic.
public class NotificationPatientServiceImpl implements NotificationPatientService {

    private final ProviderPatientConnecte currentPatientProvider;
    private final NotificationPatientRepository notificationRepository;
    private final NotificationPatientMapper notificationMapper;

    @Override
    @Transactional(readOnly = true)
// Lists notifications for the currently authenticated patient.
    public List<NotificationPatientResponse> getNotifications() {
        var patient = currentPatientProvider.getAuthenticatedPatient();

        return notificationRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId())
                .stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
// Marks a notification as read after ownership validation.
    public NotificationPatientResponse markAsRead(String notificationId) {
        var patient = currentPatientProvider.getAuthenticatedPatient();
        Long parsedId = parseIdentifier(notificationId, "id");

        NotificationPatient notification = notificationRepository
                .findByIdAndPatientId(parsedId, patient.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));

        notification.setRead(true);

        NotificationPatient savedNotification = notificationRepository.save(notification);
        return notificationMapper.toResponse(savedNotification);
    }

// Parses one numeric identifier from a string path variable.
    private Long parseIdentifier(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required");
        }

        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException exception) {
            throw new BadRequestException(fieldName + " must be a valid numeric identifier");
        }
    }
}


